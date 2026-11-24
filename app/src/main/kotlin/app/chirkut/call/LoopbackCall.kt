package app.chirkut.call

import android.content.Context
import app.chirkut.settings.LowData
import kotlinx.coroutines.flow.StateFlow

/**
 * A call from this phone to itself, to hear the sound quality: you hear your own voice back.
 * [onEnded] is called once the call is over and everything is let go.
 */
class LoopbackCall(context: Context, private val onEnded: () -> Unit) {
    private val media = CallMedia(context)
    private val signalling = LoopbackSignalling()
    private val listener = LoopbackPeer(media, signalling.callee)
    private val engine = CallEngine(media, ownVoice(), testOptions()) { release() }

    val state: StateFlow<CallState> = engine.state
    val liveStats: StateFlow<LiveStats> get() = engine.liveStats

    fun start() {
        listener.start()
        engine.start()
    }

    fun stop() = engine.hangUp()

    // Nobody stands behind the other end: it is this phone, listening.
    private fun ownVoice() =
        PeerLink(CallPerson(ByteArray(0), ""), signalling.caller, CallRole.Caller)

    private fun release() {
        listener.close()
        media.release()
        onEnded()
    }
}

private fun testOptions() = CallOptions(
    lowData = LowData.Never,
    hideInternetAddress = false
)
