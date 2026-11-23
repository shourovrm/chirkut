package app.chirkut.call

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.webrtc.EglBase
import org.webrtc.VideoTrack

private const val TAG = "CallEngine"

/**
 * One call, from ringing to the end. It builds the connection, keeps the sound routed and
 * the app alive, and hands a [CallQualityReport] to [onReport] when the call ends.
 */
class CallEngine(
    private val media: CallMedia,
    private val signalling: CallSignalling,
    private val options: CallOptions,
    private val onReport: (CallQualityReport) -> Unit
) {
    private val holder = CallStateHolder(::finish)
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, failure ->
            Log.e(TAG, "The call stopped because of an unexpected failure", failure)
            holder.dispatch(CallEvent.Failed)
        }
    )
    private val audio = CallAudio(media.context)
    private val network = NetworkWatcher(media.context) { metered ->
        peer.networkChanged(metered)
    }
    private val peer by lazy {
        CallPeer(media, options, signalling, scope, holder::dispatch)
    }
    private val monitor by lazy { CallMonitor(peer, holder) }
    private var monitoring: Job? = null

    val state: StateFlow<CallState> = holder.state

    /** Our own picture and the other person's, while either is sent. */
    val localVideo: StateFlow<VideoTrack?> get() = peer.video.track
    val remoteVideo: StateFlow<VideoTrack?> get() = peer.remoteVideo

    /** What a picture on screen needs to draw video. */
    val eglContext: EglBase.Context get() = media.eglBase.eglBaseContext

    /** The live numbers of the call, once a second. */
    val liveStats: StateFlow<LiveStats> get() = monitor.live

    /** True for a call that someone else started. */
    val isIncoming: Boolean = options.role == CallRole.Callee

    /** True when low data is in force on the network the call is using now. */
    val lowData: Boolean get() = isLowData(options.lowData, network.isMetered)

    fun start() {
        CallService.onHangUpRequested = ::hangUp
        CallService.start(media.context)
        audio.start(video = options.video)
        network.start()
        // The picture is added before the voice: the other phone reads the first offer to tell a
        // video call from a voice call, so that offer must already carry the video.
        if (options.video) addVideo()
        peer.start(network.isMetered)
        scope.launch { signalling.incoming.collect { receive(it) } }
        // The speaker switch shows where the sound really goes: a headset keeps it off.
        scope.launch {
            audio.route.collect { route ->
                holder.change { it.copy(speaker = route == AudioRoute.Speaker) }
            }
        }
        scope.launch {
            combine(peer.video.track, peer.remoteVideo) { ours, theirs ->
                ours != null || theirs != null
            }.collect { showing -> holder.change { it.copy(video = showing) } }
        }
        monitoring = scope.launch { monitor.run() }
    }

    /** Takes an incoming call. */
    fun answer() {
        holder.dispatch(CallEvent.Answered)
        scope.launch { peer.answer() }
    }

    /** Ends the call; for an incoming call that has not been answered this declines it. */
    fun hangUp() {
        val declining = isIncoming && state.value.phase == CallPhase.Ringing
        val signal = if (declining) SignalMessage.Decline else SignalMessage.HangUp
        val event = if (declining) CallEvent.Declined else CallEvent.HungUp
        scope.launch {
            signalling.send(signal)
            holder.dispatch(event)
        }
    }

    fun setMuted(muted: Boolean) {
        peer.audio.setMuted(muted)
        holder.change { it.copy(muted = muted) }
    }

    fun setSpeaker(on: Boolean) = audio.setSpeaker(on)

    fun addVideo() {
        try {
            peer.video.start(videoQuality(lowData))
        } catch (failure: CameraUnavailableException) {
            Log.w(TAG, "The call goes on with sound only", failure)
        }
    }

    /** Stops sending our picture; the call goes on with sound only if theirs stops too. */
    fun stopVideo() = peer.video.stop()

    fun switchCamera() = peer.video.switchCamera()

    private suspend fun receive(message: SignalMessage) {
        when (message) {
            SignalMessage.HangUp -> holder.dispatch(CallEvent.HungUp)
            SignalMessage.Decline -> holder.dispatch(CallEvent.Declined)
            else -> peer.receive(message)
        }
    }

    private fun finish(reason: EndReason) {
        scope.launch {
            monitoring?.cancelAndJoin()
            network.stop()
            audio.stop()
            peer.close()
            CallService.onHangUpRequested = null
            CallService.stop(media.context)
            val outcome = CallOutcome(state.value.elapsedSeconds, reason, holder.reconnects)
            onReport(CallQualityReport(outcome, monitor.mediaQuality(), phoneFacts(network.kind())))
            scope.cancel()
        }
    }
}
