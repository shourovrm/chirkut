package app.chirkut.community

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.OutputStream
import java.security.SecureRandom
import kotlin.experimental.xor

// The parts of RFC 6455 that a phone which only listens needs.
private const val FINAL = 0x80
private const val MASKED = 0x80
private const val OPCODE = 0x0F
private const val LENGTH = 0x7F
private const val LENGTH_IN_2_BYTES = 126
private const val LENGTH_IN_8_BYTES = 127
private const val TEXT = 1
private const val CLOSE = 8
private const val PING = 9
private const val PONG = 10
private const val MASK_BYTES = 4
private const val MOST_IN_SMALL_FRAME = 125

// The server answers this text with the next one. Any other text it sends is a message.
private const val PING_TEXT = "ping"
private const val PING_ANSWER = "pong"

/** Reads what the server sends on an open WebSocket and sends the small frames it needs. */
class WebSocketFrames(private val input: DataInputStream, private val output: OutputStream) {
    private val random = SecureRandom()

    /** Waits for a frame: whether it tells of a message, or null when the server closed. */
    fun readIsNews(): Boolean? {
        val opcode = input.readUnsignedByte() and OPCODE
        val length = readLength()
        when (opcode) {
            CLOSE -> return null
            PING -> send(PONG, readSmall(length))
            // A message is collected from the mailbox, so it is not read here.
            else -> skip(length)
        }
        return opcode == TEXT && length != PING_ANSWER.length.toLong()
    }

    /** Tells the server that this phone still listens. The server answers it. */
    fun ping() = send(TEXT, PING_TEXT.encodeToByteArray())

    private fun readLength(): Long = when (val short = input.readUnsignedByte() and LENGTH) {
        LENGTH_IN_2_BYTES -> input.readUnsignedShort().toLong()
        LENGTH_IN_8_BYTES -> input.readLong()
        else -> short.toLong()
    }

    private fun readSmall(length: Long): ByteArray {
        if (length > MOST_IN_SMALL_FRAME) throw IOException("a ping of $length bytes")
        return ByteArray(length.toInt()).also(input::readFully)
    }

    private fun skip(length: Long) {
        var left = length
        while (left > 0) {
            val skipped = input.skip(left)
            if (skipped > 0) left -= skipped else left -= readOne()
        }
    }

    private fun readOne(): Int {
        if (input.read() < 0) throw EOFException("the connection closed inside a frame")
        return 1
    }

    // What a phone sends must be masked with fresh random bytes. A ping answer and our own
    // ping come from different threads, so each frame is written as one piece.
    @Synchronized
    private fun send(opcode: Int, payload: ByteArray) {
        val mask = ByteArray(MASK_BYTES).also { random.nextBytes(it) }
        val frame = ByteArrayOutputStream()
        frame.write(FINAL or opcode)
        frame.write(MASKED or payload.size)
        frame.write(mask)
        payload.forEachIndexed { index, byte ->
            frame.write((byte xor mask[index % MASK_BYTES]).toInt())
        }
        output.write(frame.toByteArray())
        output.flush()
    }
}
