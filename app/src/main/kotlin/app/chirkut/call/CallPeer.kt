package app.chirkut.call

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.webrtc.AudioTrack
import org.webrtc.IceCandidate
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.RTCStatsReport
import org.webrtc.RtpReceiver
import org.webrtc.SessionDescription
import org.webrtc.VideoTrack

/**
 * The connection with one person and the negotiation around it. The caller makes every offer,
 * and a callee that offers at the same moment gives way, so the two never talk over each other.
 */
class CallPeer(
    media: CallMedia,
    options: CallOptions,
    private val link: PeerLink,
    private val scope: CoroutineScope,
    private val onEvent: (CallEvent) -> Unit
) {
    // Held while a description is built or sent, so a candidate never overtakes its offer.
    private val negotiating = Mutex()
    private var accepted = link.role != CallRole.Callee
    private var closed = false
    private val peer: PeerConnection = requireNotNull(
        media.factory.createPeerConnection(iceConfiguration(options), Observer())
    ) { "The phone could not prepare a call" }

    private val remote = MutableStateFlow<VideoTrack?>(null)

    /** What this connection sends. */
    val sent = SentMedia(peer)

    val theirPicture = TheirPicture(peer)

    /** The other person's picture, while they send one. */
    val remoteVideo: StateFlow<VideoTrack?> = remote.asStateFlow()

    /**
     * Adds the voice and, while our camera is on, the picture. Both go in before the first
     * offer is made, because the other phone reads that offer to tell a video call from a
     * voice call. A callee's voice waits until the call is answered.
     */
    suspend fun start(voice: AudioTrack, picture: VideoTrack?, pictureBitrate: Int) =
        negotiating.withLock {
            if (accepted) sent.sendVoice(voice)
            if (picture != null) sent.sendVideo(picture, pictureBitrate)
        }

    /** Takes the call: our voice goes in, and an offer that came already is answered. */
    suspend fun answer(voice: AudioTrack) = negotiating.withLock {
        accepted = true
        sent.sendVoice(voice)
        if (peer.signalingState() == PeerConnection.SignalingState.HAVE_REMOTE_OFFER) {
            sendAnswer()
        }
    }

    /** The phone changed network: look for a new route and fit the voice to the new network. */
    fun networkChanged(audioBitsPerSecond: Int) {
        peer.restartIce()
        sent.limitAudio(audioBitsPerSecond)
    }

    suspend fun send(message: SignalMessage) = link.signalling.send(message)

    suspend fun receive(message: SignalMessage) {
        when (message) {
            is SignalMessage.Offer -> acceptOffer(message.sdp)
            is SignalMessage.Answer -> acceptAnswer(message.sdp)
            is SignalMessage.Candidate -> peer.addIceCandidate(
                IceCandidate(message.sdpMid, message.sdpMLineIndex, message.sdp)
            )
            SignalMessage.Ringing -> onEvent(CallEvent.Rang)
            SignalMessage.HangUp, SignalMessage.EndForEveryone -> onEvent(CallEvent.HungUp)
            SignalMessage.Decline -> onEvent(CallEvent.Declined)
            // The call center introduces the people a Members step names, and the engine notes
            // who is muted.
            is SignalMessage.Members, is SignalMessage.Microphone -> Unit
        }
    }

    /** The numbers of this connection, or null once it is closed. */
    suspend fun stats(): RTCStatsReport? = if (closed) null else peer.awaitStats()

    /** Closes the connection; the voice and the picture belong to the call and stay. */
    @Synchronized
    fun close() {
        if (closed) return
        closed = true
        peer.close()
        peer.dispose()
    }

    private suspend fun acceptOffer(sdp: String) = negotiating.withLock {
        if (peer.signalingState() == PeerConnection.SignalingState.HAVE_LOCAL_OFFER) {
            if (link.role == CallRole.Caller) return@withLock
            peer.awaitLocalDescription(SessionDescription(SessionDescription.Type.ROLLBACK, ""))
        }
        peer.awaitRemoteDescription(SessionDescription(SessionDescription.Type.OFFER, sdp))
        if (accepted) sendAnswer()
    }

    private suspend fun acceptAnswer(sdp: String) = negotiating.withLock {
        peer.awaitRemoteDescription(SessionDescription(SessionDescription.Type.ANSWER, sdp))
        onEvent(CallEvent.Answered)
    }

    private suspend fun sendAnswer() {
        val answer = peer.awaitAnswer().withOpusProtection()
        peer.awaitLocalDescription(answer)
        link.signalling.send(SignalMessage.Answer(answer.description))
    }

    private suspend fun negotiate() = negotiating.withLock {
        val mayOffer = accepted && peer.signalingState() == PeerConnection.SignalingState.STABLE
        if (!mayOffer) return@withLock
        val offer = peer.awaitOffer().withOpusProtection()
        peer.awaitLocalDescription(offer)
        link.signalling.send(SignalMessage.Offer(offer.description, link.with, link.starter))
    }

    private inner class Observer : PeerObserver() {
        private var connectedOnce = false

        override fun onIceCandidate(candidate: IceCandidate) {
            val message = SignalMessage.Candidate(
                candidate.sdpMid,
                candidate.sdpMLineIndex,
                candidate.sdp
            )
            scope.launch { negotiating.withLock { link.signalling.send(message) } }
        }

        override fun onRenegotiationNeeded() {
            scope.launch { negotiate() }
        }

        override fun onAddTrack(receiver: RtpReceiver, streams: Array<out MediaStream>) {
            (receiver.track() as? VideoTrack)?.let { remote.value = it }
        }

        override fun onRemoveTrack(receiver: RtpReceiver) {
            if (receiver.track() is VideoTrack) remote.value = null
        }

        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
            when (state) {
                PeerConnection.IceConnectionState.CONNECTED,
                PeerConnection.IceConnectionState.COMPLETED -> {
                    connectedOnce = true
                    onEvent(CallEvent.MediaConnected)
                }
                PeerConnection.IceConnectionState.DISCONNECTED -> onEvent(CallEvent.MediaLost)
                PeerConnection.IceConnectionState.FAILED -> failed()
                else -> Unit
            }
        }

        // A route that fails after sound has flowed is looked for again; before that it is final.
        private fun failed() {
            if (!connectedOnce) {
                onEvent(CallEvent.Failed)
                return
            }
            peer.restartIce()
            onEvent(CallEvent.MediaLost)
        }
    }
}

private fun SessionDescription.withOpusProtection() =
    SessionDescription(type, withOpusProtection(description))
