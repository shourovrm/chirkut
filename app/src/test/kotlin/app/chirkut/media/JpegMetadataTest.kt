package app.chirkut.media

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class JpegMetadataTest {
    private val start = byteArrayOf(0xFF.toByte(), 0xD8.toByte())
    private val end = byteArrayOf(0xFF.toByte(), 0xD9.toByte())

    // A scan header, then picture data with a stuffed 0xFF and a restart marker inside.
    private val scan = segment(0xDA, "scan") +
        byteArrayOf(1, 0xFF.toByte(), 0, 2, 0xFF.toByte(), 0xD0.toByte(), 3)

    private fun segment(marker: Int, text: String): ByteArray {
        val body = text.toByteArray(Charsets.ISO_8859_1)
        return byteArrayOf(0xFF.toByte(), marker.toByte(), 0, (body.size + 2).toByte()) + body
    }

    private fun cleaned(jpeg: ByteArray): ByteArray {
        val file = File.createTempFile("photo", ".jpg")
        try {
            file.writeBytes(jpeg)
            removeJpegMetadata(file)
            return file.readBytes()
        } finally {
            file.delete()
        }
    }

    @Test
    fun whatThePictureNeedsStays() {
        val nul = Char(0)
        val jpeg = start + segment(0xE0, "JFIF") + segment(0xE1, "Exif$nul${nul}turned") +
            segment(0xE2, "ICC_PROFILE${nul}colours") + segment(0xEE, "Adobe") +
            segment(0xDB, "table") + scan + end

        assertArrayEquals(jpeg, cleaned(jpeg))
    }

    @Test
    fun everythingElseIsRemoved() {
        val jpeg = start + segment(0xE1, "http://ns.adobe.com/xap/1.0/") + segment(0xE2, "MPF") +
            segment(0xE4, "maker") + segment(0xED, "Photoshop") + segment(0xEF, "maker") +
            segment(0xFE, "comment") + scan + end + "a hidden video".toByteArray()

        assertArrayEquals(start + scan + end, cleaned(jpeg))
    }
}
