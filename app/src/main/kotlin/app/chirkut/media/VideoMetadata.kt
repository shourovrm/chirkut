package app.chirkut.media

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

private const val HEADER_BYTES = 8
private const val LARGE_HEADER_BYTES = 16
private const val TYPE_BYTES = 4
private const val UNSIGNED_INT_MASK = 0xFFFFFFFFL
private const val SIZE_TO_END = 0L
private const val SIZE_IS_LARGE = 1L
private const val ZERO_CHUNK_BYTES = 8192

// The boxes that hold other boxes we look into: moov, then trak, then mdia.
private const val CONTAINER_LEVELS = 3

// Version and flags come first in a header box, then the created and changed times.
private const val VERSION_AND_FLAGS_BYTES = 4
private const val TIMES_BYTES_VERSION_0 = 8
private const val TIMES_BYTES_VERSION_1 = 16

private val OPENING_BOXES = setOf("ftyp", "moov", "mdat")
private val REMOVED_BOXES = setOf("udta", "meta", "uuid")
private val CONTAINER_BOXES = setOf("moov", "trak", "mdia")
private val TIMED_BOXES = setOf("mvhd", "tkhd", "mdhd")
private val FREE_BOX = "free".toByteArray(Charsets.ISO_8859_1)

private class Box(val start: Long, val type: String, val headerBytes: Int, val end: Long) {
    val contentStart get() = start + headerBytes
}

/**
 * Takes the location, the device details and the times out of an MP4, MOV or 3GP file, in
 * place: no byte moves, so the picture and sound are untouched and a big file is never read
 * into memory. Returns false, with the file unchanged, when it is no such file. Throws
 * IOException when a box has an impossible size. Blocks, so call it off the main thread.
 */
fun removeVideoMetadata(file: File): Boolean {
    RandomAccessFile(file, "rw").use { video ->
        if (!video.startsWithKnownBox()) return false
        video.cleanBoxes(0, video.length(), level = 0)
    }
    return true
}

private fun RandomAccessFile.startsWithKnownBox(): Boolean {
    if (length() < HEADER_BYTES) return false
    seek(TYPE_BYTES.toLong())
    return readType() in OPENING_BOXES
}

// Walks the boxes from [start] to [end]; a box that says it is bigger than its parent throws.
private fun RandomAccessFile.cleanBoxes(start: Long, end: Long, level: Int) {
    var position = start
    while (position < end) {
        val box = readBox(position, end)
        when {
            box.type in REMOVED_BOXES -> erase(box)
            box.type in TIMED_BOXES -> clearTimes(box)
            box.type in CONTAINER_BOXES && level < CONTAINER_LEVELS ->
                cleanBoxes(box.contentStart, box.end, level + 1)
        }
        position = box.end
    }
}

private fun RandomAccessFile.readBox(start: Long, parentEnd: Long): Box {
    val room = parentEnd - start
    if (room < HEADER_BYTES) throw IOException("a box at $start is cut short")
    seek(start)
    val size = readInt().toLong() and UNSIGNED_INT_MASK
    val type = readType()
    var headerBytes = HEADER_BYTES
    var boxBytes = size
    if (size == SIZE_IS_LARGE) {
        if (room < LARGE_HEADER_BYTES) throw IOException("a box at $start is cut short")
        headerBytes = LARGE_HEADER_BYTES
        boxBytes = readLong()
    }
    if (size == SIZE_TO_END) boxBytes = room
    if (boxBytes < headerBytes || boxBytes > room) {
        throw IOException("the box $type at $start has size $boxBytes")
    }
    return Box(start, type, headerBytes, start + boxBytes)
}

private fun RandomAccessFile.readType(): String {
    val bytes = ByteArray(TYPE_BYTES)
    readFully(bytes)
    return String(bytes, Charsets.ISO_8859_1)
}

// The box becomes free space, which players skip, so the boxes after it keep their places.
private fun RandomAccessFile.erase(box: Box) {
    seek(box.start + TYPE_BYTES)
    write(FREE_BOX)
    zero(box.contentStart, box.end)
}

private fun RandomAccessFile.clearTimes(box: Box) {
    seek(box.contentStart)
    val timesBytes = when (read()) {
        0 -> TIMES_BYTES_VERSION_0
        1 -> TIMES_BYTES_VERSION_1
        else -> return
    }
    if (box.end - box.contentStart < VERSION_AND_FLAGS_BYTES + timesBytes) {
        throw IOException("the box ${box.type} at ${box.start} is too short")
    }
    val timesStart = box.contentStart + VERSION_AND_FLAGS_BYTES
    zero(timesStart, timesStart + timesBytes)
}

private fun RandomAccessFile.zero(from: Long, to: Long) {
    val zeros = ByteArray(ZERO_CHUNK_BYTES)
    seek(from)
    var left = to - from
    while (left > 0) {
        val chunk = minOf(left, zeros.size.toLong()).toInt()
        write(zeros, 0, chunk)
        left -= chunk
    }
}
