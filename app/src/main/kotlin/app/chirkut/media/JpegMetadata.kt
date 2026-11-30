package app.chirkut.media

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

private const val MARKER_START = 0xFF
private const val SOI = 0xD8
private const val EOI = 0xD9
private const val SOS = 0xDA
private const val APP0 = 0xE0
private const val APP1 = 0xE1
private const val APP2 = 0xE2
private const val APP14 = 0xEE
private const val APP15 = 0xEF
private const val COM = 0xFE
private const val RESTART_FIRST = 0xD0
private const val RESTART_LAST = 0xD7
private const val LENGTH_FIELD_BYTES = 2

// "Exif" and two zero bytes start the body of an Exif segment.
private val EXIF_HEADER = "Exif".toByteArray(Charsets.ISO_8859_1) + byteArrayOf(0, 0)
private val COLOUR_PROFILE_HEADER = "ICC_PROFILE".toByteArray(Charsets.ISO_8859_1) + byteArrayOf(0)

/**
 * Takes the comments and app segments (XMP, IPTC, what phone makers add) out of a JPEG, and
 * anything after the end of the picture (a motion photo hides its video there). Only the app
 * segments needed to show it stay: JFIF, the colour profile, Adobe's colour transform and Exif
 * with the orientation, which ExifInterface has cleaned before this runs. The file stays as it
 * was when this throws IOException. Blocks, so call it off the main thread.
 */
fun removeJpegMetadata(file: File) = file.rewrite(::copyCleanJpeg)

private fun copyCleanJpeg(input: DataInputStream, output: OutputStream) {
    if (input.readUnsignedByte() != MARKER_START || input.readUnsignedByte() != SOI) {
        throw IOException("not a JPEG")
    }
    writeMarker(output, SOI)
    var marker = readMarker(input)
    while (marker != EOI) {
        val length = input.readUnsignedShort()
        if (length < LENGTH_FIELD_BYTES) throw IOException("a JPEG segment has length $length")
        val body = ByteArray(length - LENGTH_FIELD_BYTES)
        input.readFully(body)
        if (isKept(marker, body)) {
            writeMarker(output, marker)
            output.write(length shr Byte.SIZE_BITS)
            output.write(length)
            output.write(body)
        }
        marker = if (marker == SOS) copyScan(input, output) else readMarker(input)
    }
    writeMarker(output, EOI)
}

// An app segment starts with the name of what it holds, and one number can hold several kinds.
private fun isKept(marker: Int, body: ByteArray): Boolean = when (marker) {
    APP0, APP14 -> true
    APP1 -> body.startsWith(EXIF_HEADER)
    APP2 -> body.startsWith(COLOUR_PROFILE_HEADER)
    COM, in APP0..APP15 -> false
    else -> true
}

private fun ByteArray.startsWith(header: ByteArray): Boolean =
    size >= header.size && copyOf(header.size).contentEquals(header)

private fun writeMarker(output: OutputStream, marker: Int) {
    output.write(MARKER_START)
    output.write(marker)
}

// A marker is 0xFF and a code, possibly after extra 0xFF fill bytes.
private fun readMarker(input: DataInputStream): Int {
    if (input.readUnsignedByte() != MARKER_START) throw IOException("a JPEG segment is misplaced")
    return readMarkerCode(input)
}

private fun readMarkerCode(input: DataInputStream): Int {
    var code = input.readUnsignedByte()
    while (code == MARKER_START) code = input.readUnsignedByte()
    return code
}

// Copies the picture data of one scan and returns the marker that ends it. Inside the data
// 0xFF 0x00 is a data byte and a restart marker is part of the scan; any other marker ends it.
private fun copyScan(input: DataInputStream, output: OutputStream): Int {
    while (true) {
        val byte = input.readUnsignedByte()
        if (byte != MARKER_START) {
            output.write(byte)
            continue
        }
        val code = readMarkerCode(input)
        if (code != 0 && code !in RESTART_FIRST..RESTART_LAST) return code
        writeMarker(output, code)
    }
}
