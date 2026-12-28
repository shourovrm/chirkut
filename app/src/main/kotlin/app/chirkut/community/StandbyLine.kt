package app.chirkut.community

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * An open live connection that says nothing until it is asked whether it still lives.
 * [close] must end a read that is waiting.
 */
class StandbyLine(private val frames: WebSocketFrames, private val close: () -> Unit) {
    private val heard = Channel<Unit>(Channel.CONFLATED)

    /**
     * Reads until the server closes, calling [onNews] at each message. It blocks its thread.
     * Throws IOException when the line is lost or [close]d.
     */
    fun read(onNews: () -> Unit) {
        var isNews = frames.readIsNews()
        while (isNews != null) {
            heard.trySend(Unit)
            if (isNews) onNews()
            isNews = frames.readIsNews()
        }
    }

    /**
     * Pings the server. When nothing at all is read within [withinMillis], closes the line
     * and returns false. [read] must be running. Throws IOException when the ping cannot be sent.
     */
    suspend fun answers(withinMillis: Long): Boolean {
        // What was read before this ping does not answer it.
        heard.tryReceive()
        withContext(Dispatchers.IO) { frames.ping() }
        val answered = withTimeoutOrNull(withinMillis) { heard.receive() } != null
        if (!answered) close()
        return answered
    }
}
