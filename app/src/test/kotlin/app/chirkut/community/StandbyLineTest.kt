package app.chirkut.community

import java.io.DataInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A masked ping: 2 bytes of header, 4 of mask and the 4 of "ping".
private const val PING_BYTES = 10

class StandbyLineTest {
    private val listening = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
    private val phone = Socket(listening.inetAddress, listening.localPort)
    private val server = listening.accept()
    private val news = AtomicInteger()

    private val line = StandbyLine(
        WebSocketFrames(DataInputStream(phone.getInputStream()), phone.getOutputStream()),
        phone::close
    )

    private val reading = thread {
        try {
            line.read { news.incrementAndGet() }
        } catch (expected: IOException) {
            // Each test ends by closing the line.
        }
    }

    @After
    fun close() {
        phone.close()
        server.close()
        listening.close()
        reading.join()
    }

    // Waits for the ping and then sends the text frame.
    private fun answerPingWith(text: String) = thread {
        DataInputStream(server.getInputStream()).readFully(ByteArray(PING_BYTES))
        val frame = byteArrayOf(0x81.toByte(), text.length.toByte()) + text.encodeToByteArray()
        server.getOutputStream().write(frame)
    }

    @Test
    fun anAnswerKeepsTheLine() = runBlocking {
        answerPingWith("pong")

        assertTrue(line.answers(5_000))

        assertFalse(phone.isClosed)
        assertEquals(0, news.get())
    }

    @Test
    fun silenceClosesTheLine() = runBlocking {
        assertFalse(line.answers(200))

        assertTrue(phone.isClosed)
    }

    @Test
    fun aMessageIsASignOfLifeToo() = runBlocking {
        answerPingWith("{}")

        assertTrue(line.answers(5_000))

        assertFalse(phone.isClosed)
        // The reading thread counts the message after it has reported the sign of life.
        phone.shutdownInput()
        reading.join()
        assertEquals(1, news.get())
    }
}
