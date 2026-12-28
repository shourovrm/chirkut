package app.chirkut.community

import android.util.Log
import app.chirkut.encryption.Identity
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.security.SecureRandom
import java.util.Base64
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LOG_TAG = "LiveConnection"
private const val HTTPS_PORT = 443
private const val CONNECT_MILLIS = 10_000
private const val PING_MILLIS = 10_000L

// Each ping is answered, so this long without a word means the connection is gone.
private const val SILENCE_MILLIS = 25_000
private const val KEY_BYTES = 16
private const val SWITCHING_PROTOCOLS = "HTTP/1.1 101"

// Connecting and reading block their thread. Closing the socket is what ends them when the
// coroutine is cancelled.
internal fun CoroutineScope.closeWhenCancelled(socket: Socket): Job = launch {
    try {
        awaitCancellation()
    } finally {
        socket.close()
    }
}

/**
 * Tells at once when a message arrives for this member, over the WebSocket GET /live of
 * docs/server.md. Android has no WebSocket of its own, and all this one must do is notice
 * that something came: the messages themselves are collected from the mailbox.
 */
class LiveConnection(origin: String, communityId: String, private val identity: Identity) {
    private val host = URI(origin).host
    private val port = URI(origin).port.takeIf { it > 0 } ?: HTTPS_PORT
    private val request = ApiRequest("GET", "/c/$communityId/live")

    /** A WebSocket the server has taken: [socket] for its read timeout, [frames] to talk on it. */
    class Open(val socket: SSLSocket, val frames: WebSocketFrames)

    /**
     * Stays connected until it is cancelled or the connection is lost. [onNews] is called once
     * connected, because something may have come before, and at each message after that.
     */
    suspend fun listen(onNews: () -> Unit) {
        try {
            Socket().use { plain -> listenOn(plain, onNews) }
        } catch (lost: IOException) {
            Log.i(LOG_TAG, "The live connection ended: ${lost.javaClass.simpleName}")
        }
    }

    private suspend fun listenOn(plain: Socket, onNews: () -> Unit) = coroutineScope {
        val closer = closeWhenCancelled(plain)
        withContext(Dispatchers.IO) {
            val frames = open(plain).frames
            onNews()
            val pinging = keepPinging(frames)
            var isNews = frames.readIsNews()
            while (isNews != null) {
                if (isNews) onNews()
                isNews = frames.readIsNews()
            }
            pinging.cancel()
        }
        closer.cancel()
    }

    private fun CoroutineScope.keepPinging(frames: WebSocketFrames) = launch {
        while (true) {
            delay(PING_MILLIS)
            frames.ping()
        }
    }

    /**
     * Connects [plain] and asks the server for the WebSocket. It blocks its thread. The caller
     * closes [plain]. Throws IOException.
     */
    fun open(plain: Socket): Open {
        plain.connect(InetSocketAddress(host, port), CONNECT_MILLIS)
        val socket = secure(plain)
        return Open(socket, upgrade(socket))
    }

    // The certificate must be valid and name this host, as for every other request.
    private fun secure(plain: Socket): SSLSocket {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val socket = factory.createSocket(plain, host, port, true) as SSLSocket
        socket.sslParameters = socket.sslParameters.apply {
            endpointIdentificationAlgorithm = "HTTPS"
        }
        socket.soTimeout = SILENCE_MILLIS
        socket.startHandshake()
        return socket
    }

    private fun upgrade(socket: SSLSocket): WebSocketFrames {
        val key = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
        val seconds = System.currentTimeMillis() / MILLIS_PER_SECOND
        val lines = listOf(
            "GET ${request.path} HTTP/1.1",
            "Host: $host",
            "Upgrade: websocket",
            "Connection: Upgrade",
            "Sec-WebSocket-Version: 13",
            "Sec-WebSocket-Key: ${Base64.getEncoder().encodeToString(key)}",
            "Authorization: ${authorizationHeader(identity, request, seconds)}"
        )
        socket.outputStream.write(lines.joinToString("\r\n", postfix = "\r\n\r\n").toByteArray())
        val input = DataInputStream(socket.inputStream.buffered())
        val status = input.readHeaderLine()
        if (!status.startsWith(SWITCHING_PROTOCOLS)) throw IOException("refused: $status")
        do {
            val header = input.readHeaderLine()
        } while (header.isNotEmpty())
        return WebSocketFrames(input, socket.outputStream)
    }
}

private fun DataInputStream.readHeaderLine(): String {
    val line = StringBuilder()
    while (true) {
        val next = read()
        if (next < 0) throw EOFException("the connection closed during its first answer")
        if (next == '\n'.code) return line.toString().trimEnd('\r')
        line.append(next.toChar())
    }
}
