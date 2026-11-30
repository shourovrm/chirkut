package app.chirkut.media

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

private const val HEADER_BYTES = 6
private const val SCREEN_BYTES = 7
private const val SCREEN_PACKED_AT = 4
private const val IMAGE_DESCRIPTOR_BYTES = 9
private const val IMAGE_PACKED_AT = 8
private const val COLOUR_TABLE_FLAG = 0x80
private const val COLOUR_TABLE_SIZE_MASK = 7
private const val COLOUR_BYTES = 3
private const val BYTE_MASK = 0xFF

private const val IMAGE = 0x2C
private const val EXTENSION = 0x21
private const val TRAILER = 0x3B
private const val COMMENT = 0xFE
private const val APPLICATION = 0xFF

private val HEADERS = setOf("GIF87a", "GIF89a")

// The only application extensions that keep a GIF playing in a loop.
private val LOOP_EXTENSIONS = setOf("NETSCAPE2.0", "ANIMEXTS1.0")

/**
 * Takes the comments and the application data (XMP and the like) out of a GIF, and anything
 * after its end, keeping the picture and its animation. The file stays as it was when this
 * throws IOException. Blocks, so call it off the main thread.
 */
fun removeGifMetadata(file: File) = file.rewrite(::copyCleanGif)

/**
 * Runs [copy] from this file into a new file beside it, then puts the new file in its place.
 * The original is left as it was when [copy] or the replacing fails.
 */
internal fun File.rewrite(copy: (DataInputStream, OutputStream) -> Unit) {
    val cleaned = File.createTempFile("clean", ".tmp", parentFile)
    try {
        copyInto(cleaned, copy)
        if (!cleaned.renameTo(this)) throw IOException("cannot replace $this")
    } catch (e: IOException) {
        cleaned.delete()
        throw e
    }
}

private fun File.copyInto(target: File, copy: (DataInputStream, OutputStream) -> Unit) {
    DataInputStream(inputStream().buffered()).use { input ->
        target.outputStream().buffered().use { output -> copy(input, output) }
    }
}

private fun copyCleanGif(input: DataInputStream, output: OutputStream) {
    val header = copyBytes(input, output, HEADER_BYTES)
    if (String(header, Charsets.ISO_8859_1) !in HEADERS) throw IOException("not a GIF")
    val screen = copyBytes(input, output, SCREEN_BYTES)
    copyColourTable(input, output, screen[SCREEN_PACKED_AT])
    var block = input.readUnsignedByte()
    while (block != TRAILER) {
        when (block) {
            IMAGE -> copyImage(input, output)
            EXTENSION -> copyExtension(input, output)
            else -> throw IOException("unknown GIF block $block")
        }
        block = input.readUnsignedByte()
    }
    output.write(TRAILER)
}

private fun copyBytes(input: DataInputStream, output: OutputStream, count: Int): ByteArray {
    val bytes = ByteArray(count)
    input.readFully(bytes)
    output.write(bytes)
    return bytes
}

// A colour table follows when the flag is set; its size is in the low bits of the same byte.
private fun copyColourTable(input: DataInputStream, output: OutputStream, packed: Byte) {
    val flags = packed.toInt() and BYTE_MASK
    if ((flags and COLOUR_TABLE_FLAG) == 0) return
    val colours = 1 shl ((flags and COLOUR_TABLE_SIZE_MASK) + 1)
    copyBytes(input, output, colours * COLOUR_BYTES)
}

private fun copyImage(input: DataInputStream, output: OutputStream) {
    output.write(IMAGE)
    val descriptor = copyBytes(input, output, IMAGE_DESCRIPTOR_BYTES)
    copyColourTable(input, output, descriptor[IMAGE_PACKED_AT])
    copyBytes(input, output, 1)
    copySubBlocks(input, output)
}

private fun copyExtension(input: DataInputStream, output: OutputStream) {
    when (val label = input.readUnsignedByte()) {
        COMMENT -> skipSubBlocks(input)
        APPLICATION -> copyApplication(input, output)
        else -> {
            output.write(EXTENSION)
            output.write(label)
            copySubBlocks(input, output)
        }
    }
}

private fun copyApplication(input: DataInputStream, output: OutputStream) {
    val identifierBytes = input.readUnsignedByte()
    val identifier = ByteArray(identifierBytes)
    input.readFully(identifier)
    if (String(identifier, Charsets.ISO_8859_1) !in LOOP_EXTENSIONS) {
        skipSubBlocks(input)
        return
    }
    output.write(EXTENSION)
    output.write(APPLICATION)
    output.write(identifierBytes)
    output.write(identifier)
    copySubBlocks(input, output)
}

// Sub-blocks are a length byte and that many bytes, ending with a block of length zero.
private fun copySubBlocks(input: DataInputStream, output: OutputStream) {
    do {
        val length = input.readUnsignedByte()
        output.write(length)
        copyBytes(input, output, length)
    } while (length != 0)
}

private fun skipSubBlocks(input: DataInputStream) {
    do {
        val length = input.readUnsignedByte()
        input.readFully(ByteArray(length))
    } while (length != 0)
}
