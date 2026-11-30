package app.chirkut.community

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import kotlin.experimental.xor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebSocketFramesTest {
    private val sent = ByteArrayOutputStream()

    private fun reading(vararg frames: ByteArray): WebSocketFrames {
        val bytes = frames.fold(ByteArray(0)) { all, frame -> all + frame }
        return WebSocketFrames(DataInputStream(bytes.inputStream()), sent)
    }

    private fun text(content: String): ByteArray {
        val size = content.length
        val header = if (size < 126) {
            byteArrayOf(0x81.toByte(), size.toByte())
        } else {
            byteArrayOf(0x81.toByte(), 126, (size shr 8).toByte(), size.toByte())
        }
        return header + content.encodeToByteArray()
    }

    @Test
    fun aMessageIsNewsAndAPingAnswerIsNot() {
        val frames = reading(text("pong"), text("{\"id\":1}"), text("x".repeat(5000)), text("pong"))

        assertEquals(false, frames.readIsNews())
        assertEquals(true, frames.readIsNews())
        assertEquals(true, frames.readIsNews())
        assertEquals(false, frames.readIsNews())
    }

    @Test
    fun aCloseEndsTheConnection() {
        assertNull(reading(byteArrayOf(0x88.toByte(), 0)).readIsNews())
    }

    @Test
    fun aPingIsAnsweredWithItsOwnContentMasked() {
        val frames = reading(byteArrayOf(0x89.toByte(), 2, 7, 9))

        assertFalse(requireNotNull(frames.readIsNews()))

        val answer = sent.toByteArray()
        assertEquals(0x8A.toByte(), answer[0])
        assertEquals(0x82.toByte(), answer[1])
        assertEquals(7.toByte(), answer[6] xor answer[2])
        assertEquals(9.toByte(), answer[7] xor answer[3])
    }

    @Test
    fun aPingIsSentAsMaskedText() {
        reading().ping()

        val frame = sent.toByteArray()
        val text = ByteArray(4) { frame[6 + it] xor frame[2 + it] }
        assertEquals("ping", text.decodeToString())
        assertTrue(frame.size == 10)
    }

    @Test(expected = EOFException::class)
    fun aConnectionLostInsideAMessageFails() {
        reading(text("a message").copyOf(5)).readIsNews()
    }
}
