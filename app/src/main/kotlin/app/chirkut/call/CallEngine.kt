package app.chirkut.call

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.webrtc.EglBase

private const val TAG = "CallEngine"

/**
 * One call, from ringing to the end, with a connection to each other person in it. It keeps
 * the sound routed and the app alive, and hands a [CallQualityReport] to [onReport] when the
 * last person has left.
 */
class CallEngine(
    private val media: CallMedia,
    private val first: PeerLink,
    private val options: CallOptions,
    private val onReport: (CallQualityReport) -> Unit
) {
    private val holder = CallStateHolder(::peerChanged, ::finish)
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, failure ->
            Log.e(TAG, "The call stopped because of an unexpected failure", failure)
            holder.dispatch(CallEvent.Failed)
        }
    )

    // Not ended with the call: a goodbye still has to reach the others after it.
    private val goodbyes = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, failure ->
            Log.e(TAG, "A goodbye was not sent", failure)
        }
    )
    private val audio = CallAudio(media.context)
    private val tones = CallTones(media.context)
    private val peers = CallPeers(media)
    private val network = NetworkWatcher(media.context) { metered ->
        for (peer in peers.all) peer.networkChanged(audioBitrateLimit(options.lowData, metered))
    }
    private val voice = LocalAudio(media.factory)
    private val firstKey = first.person.key.toHexString()
    private val monitor = CallMonitor(peers, holder)
    private var monitoring: Job? = null

    val state: StateFlow<CallState> = holder.state

    val pictures = CallPictures(peers, media.context) { videoQuality(lowData) }

    /** What a picture on screen needs to draw video. */
    val eglContext: EglBase.Context get() = media.eglBase.eglBaseContext

    /** The live numbers of the call, once a second. */
    val liveStats: StateFlow<LiveStats> get() = monitor.live

    /** True for a call that someone else started. */
    val isIncoming: Boolean = first.role == CallRole.Callee

    /** True when low data is in force on the network the call is using now. */
    val lowData: Boolean get() = isLowData(options.lowData, network.isMetered)

    fun start() {
        CallService.onHangUpRequested = ::hangUp
        CallService.start(media.context)
        audio.start(video = options.video)
        network.start()
        if (options.video) pictures.start()
        addPeer(first)
        scope.launch {
            audio.sound.collect { sound -> holder.change { it.copy(sound = sound) } }
        }
        scope.launch {
            peers.ownPicture.collect { ours ->
                holder.change { it.copy(ownVideo = ours != null) }
            }
        }
        scope.launch {
            state.map { it.muted }.distinctUntilChanged().drop(1).collect { muted ->
                peers.sendToAll(SignalMessage.Microphone(muted))
            }
        }
        if (!isIncoming) {
            scope.launch {
                state.map { it.phase }.distinctUntilChanged().collect { tones.play(it) }
            }
        }
        monitoring = scope.launch { monitor.run() }
    }

    /**
     * Connects one more person: rings them as the [CallRole.Caller], or meets someone already
     * in the call as the [CallRole.Answerer]. Someone already connected is left as they are.
     */
    fun addPeer(link: PeerLink) {
        val key = link.person.key.toHexString()
        if (peers[key] != null) return
        val peer = CallPeer(media, options, link, scope) { event -> holder.dispatchFor(key, event) }
        val firstPhase = when (link.role) {
            CallRole.Caller -> CallPhase.Calling
            CallRole.Callee -> CallPhase.Ringing
            CallRole.Answerer -> CallPhase.Connecting
        }
        holder.add(link.person, CallConnection(firstPhase))
        val serving = scope.launch(start = CoroutineStart.LAZY) {
            launch {
                link.signalling.incoming.collect { step ->
                    if (step is SignalMessage.Microphone) holder.setMuted(key, step.muted)
                    peer.receive(step)
                }
            }
            launch { peer.remoteVideo.collect { holder.setVideo(key, it) } }
            peer.sent.limitAudio(audioBitrateLimit(options.lowData, network.isMetered))
            peer.start(voice.track(), peers.ownPicture.value, peers.pictureBitrate())
            if (link.role != CallRole.Caller) return@launch
            // A person who does not answer stops ringing when it would on their phone.
            delay(RING_MILLIS)
            val person = state.value.people.firstOrNull { it.key == key }
            val phase = person?.connection?.phase
            if (phase == CallPhase.Calling || phase == CallPhase.Ringing) {
                peer.send(SignalMessage.HangUp)
                holder.dispatchFor(key, CallEvent.NotAnswered)
            }
        }
        peers.add(key, peer, serving)
        serving.start()
    }

    /** Takes an incoming call. */
    fun answer() {
        holder.dispatchFor(firstKey, CallEvent.Answered)
        scope.launch { peers[firstKey]?.answer(voice.track()) }
    }

    /**
     * Leaves the call at once and tells the others with [goodbye], however long that takes on a
     * bad connection; an incoming call that has not been answered is declined.
     */
    fun hangUp(goodbye: SignalMessage = SignalMessage.HangUp) {
        if (state.value.phase == CallPhase.Ended) return
        val declining = isIncoming && state.value.phase == CallPhase.Ringing
        val signal = if (declining) SignalMessage.Decline else goodbye
        val event = if (declining) CallEvent.Declined else CallEvent.HungUp
        for (peer in peers.all) goodbyes.launch { peer.sendOrLog(signal) }
        holder.dispatch(event)
    }

    fun setMuted(muted: Boolean) {
        voice.setMuted(muted)
        holder.change { it.copy(muted = muted) }
    }

    fun pickSound(route: AudioRoute) = audio.pick(route)

    // The holder calls this inside its lock, so the work is handed to the scope.
    private fun peerChanged(key: String, before: CallConnection, after: CallConnection) {
        if (after.phase == CallPhase.Connected && before.phase != CallPhase.Connected) {
            val connected = state.value.others.filter { it.connection.phase == CallPhase.Connected }
            scope.launch { peers.introduce(connected.map { it.key }) }
            // Whoever connects later has not been told that this phone is muted.
            if (state.value.muted) {
                scope.launch { peers[key]?.sendOrLog(SignalMessage.Microphone(muted = true)) }
            }
        }
        val left = after.phase == CallPhase.Ended && before.phase != CallPhase.Ended
        if (left && state.value.phase != CallPhase.Ended) scope.launch { peers.drop(key) }
    }

    private fun finish(reason: EndReason) {
        scope.launch {
            monitoring?.cancelAndJoin()
            network.stop()
            tones.stop()
            audio.stop()
            peers.dropAll()
            voice.stop()
            CallService.onHangUpRequested = null
            CallService.stop(media.context)
            val outcome = CallOutcome(state.value.elapsedSeconds, reason, holder.reconnects)
            onReport(CallQualityReport(outcome, monitor.mediaQuality(), phoneFacts(network.kind())))
            scope.cancel()
        }
    }
}
