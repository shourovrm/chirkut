package app.chirkut.media

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val PLACE = "+23.8103+090.4125/"

class MediaMetadataTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun fileOf(bytes: ByteArray): File = folder.newFile().apply { writeBytes(bytes) }

    private fun box(type: String, vararg parts: ByteArray): ByteArray {
        val body = parts.fold(ByteArray(0)) { all, part -> all + part }
        val out = ByteArrayOutputStream()
        val data = DataOutputStream(out)
        data.writeInt(body.size + 8)
        data.write(type.toByteArray(Charsets.ISO_8859_1))
        data.write(body)
        return out.toByteArray()
    }

    private fun File.text() = readBytes().toString(Charsets.ISO_8859_1)

    @Test
    fun theLocationLeavesAVideoAndNothingElseMoves() {
        val place = PLACE.toByteArray()
        val movie = box("ftyp", "isom".toByteArray()) +
            box(
                "moov",
                box("trak", box("tkhd", ByteArray(84) { 7 }), box("udta", box("name", place))),
                box("udta", box("©xyz", place)),
                box("meta", place)
            ) +
            box("uuid", place) +
            box("mdat", "pictures".toByteArray())
        val file = fileOf(movie)
        val picturesAt = movie.toString(Charsets.ISO_8859_1).indexOf("mdat")

        assertTrue(removeVideoMetadata(file))

        assertFalse(PLACE in file.text())
        assertEquals(movie.size, file.readBytes().size)
        assertEquals(picturesAt, file.text().indexOf("mdat"))
        assertTrue(file.text().endsWith("pictures"))
    }

    @Test
    fun theTimesOfAVideoAreCleared() {
        // A version 0 header: version and flags, created, changed, then the time scale.
        val header = ByteArray(4) + ByteArray(8) { 9 } + byteArrayOf(0, 0, 3, -24) + ByteArray(4)
        val movie = box("ftyp", "isom".toByteArray()) + box("moov", box("mvhd", header))
        val file = fileOf(movie)

        assertTrue(removeVideoMetadata(file))

        val cleaned = file.readBytes().takeLast(header.size).toByteArray()
        val expected = ByteArray(12) + byteArrayOf(0, 0, 3, -24) + ByteArray(4)
        assertArrayEquals(expected, cleaned)
    }

    @Test
    fun aFileThatIsNoMp4IsReportedAndLeftAlone() {
        val bytes = "not a video at all".toByteArray()
        val file = fileOf(bytes)

        assertFalse(removeVideoMetadata(file))

        assertArrayEquals(bytes, file.readBytes())
    }

    @Test
    fun commentsAndXmpLeaveAGifAndTheAnimationStays() {
        val start = "GIF89a".toByteArray() + byteArrayOf(1, 0, 1, 0, 0, 0, 0)
        val loop = byteArrayOf(0x21, -1, 11) + "NETSCAPE2.0".toByteArray() +
            byteArrayOf(3, 1, 0, 0, 0)
        val xmp = byteArrayOf(0x21, -1, 11) + "XMP DataXMP".toByteArray() +
            byteArrayOf(PLACE.length.toByte()) + PLACE.toByteArray() + byteArrayOf(0)
        val comment = byteArrayOf(0x21, -2, PLACE.length.toByte()) + PLACE.toByteArray() +
            byteArrayOf(0)
        val image = byteArrayOf(0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 0x4C, 1, 0)
        val end = byteArrayOf(0x3B)
        val file = fileOf(start + loop + xmp + comment + image + end)

        removeGifMetadata(file)

        assertArrayEquals(start + loop + image + end, file.readBytes())
    }
}
