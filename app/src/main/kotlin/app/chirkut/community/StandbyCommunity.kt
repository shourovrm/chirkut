package app.chirkut.community

import android.os.SystemClock
import android.util.Log
import java.io.IOException
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val LOG_TAG = "StandbyConnection"
private const val FIRST_PAUSE_MILLIS = 3_000L
private const val ANSWER_MILLIS = 10_000L
private const val NO_READ_TIMEOUT = 0

/** The quiet line of one community: it is kept open, checked when woken and made again. */
class StandbyCommunity(
    private val service: CommunityService,
    private val wakeLock: StandbyWakeLock
) {
    private val woken = Channel<Unit>(Channel.CONFLATED)
    private val news = Channel<Unit>(Channel.CONFLATED)

    // When the line that is open now, or was open last, was made. Null while connecting.
    private var openedAt: Long? = null

    /** Runs until cancelled. Each of [wakes] asks for a check, or for a new try at once. */
    suspend fun keepConnected(wakes: Flow<Unit>): Unit = coroutineScope {
        launch { wakes.collect { woken.trySend(Unit) } }
        launch { news.receiveAsFlow().collect { wakeLock.during { service.visit() } } }
        var pause = FIRST_PAUSE_MILLIS
        while (true) {
            val live = liveNow()
            if (live != null && holdLine(live)) {
                pause = FIRST_PAUSE_MILLIS
                // Awake, or the processor could sleep through this pause until the next tick.
                wakeLock.during { pauseUnlessWoken(pause) }
            } else {
                pauseUnlessWoken(pause)
            }
            pause = pauseAfter(pause, TICK_MILLIS)
        }
    }

    private suspend fun pauseUnlessWoken(millis: Long) {
        withTimeoutOrNull(millis) { woken.receive() }
    }

    // A guest and a waiting member have no live connection. The check that runs about every
    // 15 minutes covers them. A deleted community has nothing to tell.
    private fun liveNow(): LiveConnection? {
        val record = service.community.value ?: return null
        val isThere = record.standingOf().isMember() && !record.home.gone
        return if (isThere) service.session?.live else null
    }

    // One line from connecting to its loss. True when it was open.
    private suspend fun holdLine(live: LiveConnection): Boolean {
        openedAt = null
        try {
            Socket().use { plain -> listenOn(plain, live) }
            Log.i(LOG_TAG, "The server closed the line ${lineAge()}")
        } catch (lost: IOException) {
            // Cancelling closes the socket, which is not a loss.
            currentCoroutineContext().ensureActive()
            Log.i(LOG_TAG, "The line failed ${lineAge()}: ${lost.javaClass.simpleName}")
        }
        return openedAt != null
    }

    private suspend fun listenOn(plain: Socket, live: LiveConnection): Unit = coroutineScope {
        val closer = closeWhenCancelled(plain)
        val open = wakeLock.during {
            withContext(Dispatchers.IO) {
                // A quiet line may say nothing for longer than the on-screen read timeout.
                live.open(plain).also { it.socket.soTimeout = NO_READ_TIMEOUT }
            }
        }
        openedAt = SystemClock.elapsedRealtime()
        Log.i(LOG_TAG, "Connected")
        // Something may have come before the line was open.
        askForVisit()
        val line = StandbyLine(open.frames, plain::close)
        val checking = launch { woken.receiveAsFlow().collect { checkLine(line) } }
        withContext(Dispatchers.IO) { line.read(::askForVisit) }
        checking.cancel()
        closer.cancel()
    }

    private fun askForVisit() {
        wakeLock.forHandover()
        news.trySend(Unit)
    }

    private suspend fun checkLine(line: StandbyLine): Unit = wakeLock.during {
        if (!line.answers(ANSWER_MILLIS)) {
            Log.i(LOG_TAG, "A check got no answer ${lineAge()}; the line is closed")
        }
    }

    private fun lineAge(): String {
        val since = openedAt ?: return "before it was open"
        val seconds = (SystemClock.elapsedRealtime() - since) / MILLIS_PER_SECOND
        return "after $seconds s"
    }
}
