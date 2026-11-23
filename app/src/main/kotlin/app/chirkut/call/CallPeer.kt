package app.chirkut.call

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.webrtc.IceCandidate
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.RTCStatsReport
import org.webrtc.RtpReceiver
import org.webrtc.SessionDescription
import org.webrtc.VideoTrack

private const val TAG = "CallPeer"

/**
 * One PeerConnection and the negotiation around it. The caller makes every offer, and a
 * callee that offers at the same moment gives way, so the two never talk over each other.
 */
class CallPeer(
    private val media: CallMedia,
    private val options: CallOptions,
    private val signalling: CallSignalling,
    private val scope: CoroutineScope,
    private val onEvent: (CallEvent) -> Unit
) {
    // Held while a description is built or sent, so a candidate never overtakes its offer.
    private val negotiating = Mutex()
    private var accepted = options.role == CallRole.Caller
    private val peer: PeerConnection = requireNotNull(
        media.factory.createPeerConnection(iceConfiguration(options), Observer())
    ) { "The phone could not prepare a call" }

    private val remote = MutableStateFlow<VideoTrack?>(null)

    val audio = LocalAudio(media.factory, peer)
    val video = LocalVideo(media, peer)

    /** The other person's picture, while they send one. */
    val remoteVideo: StateFlow<VideoTrack?> = remote.asStateFlow()

    /**
     * Adds the voice and, for a video call, the picture. Both go in before the first offer is
     * made, because the other phone reads that offer to tell a video call from a voice call.
     */
    suspend fun start(metered: Boolean, firstVideo: VideoQuality?) = negotiating.withLock {
        audio.limitBitrate(audioBitrateLimit(options.lowData, metered))
        if (options.role == CallRole.Caller) audio.start()
        if (firstVideo != null) startVideo(firstVideo)
    }

    /** Sends our picture; without a camera the call goes on with sound only. */
    fun startVideo(quality: VideoQuality) {
        try {
            video.start(quality)
        } catch (failure: CameraUnavailableException) {
            Log.w(TAG, "The call goes on with sound only", failure)
        }
    }

    /** The phone changed network: look for a new route and fit the bitrate to the new network. */
    fun networkChanged(metered: Boolean) {
        peer.restartIce()
        audio.limitBitrate(audioBitrateLimit(options.lowData, metered))
    }

    suspend fun receive(message: SignalMessage) {
        when (message) {
            is SignalMessage.Offer -> acceptOffer(message.sdp)
            is SignalMessage.Answer -> acceptAnswer(message.sdp)
            is SignalMessage.Candidate -> peer.addIceCandidate(
                IceCandidate(message.sdpMid, message.sdpMLineIndex, message.sdp)
            )
            SignalMessage.HangUp, SignalMessage.Decline -> Unit
        }
    }

    suspend fun answer() = negotiating.withLock {
        accepted = true
        if (peer.signalingState() == PeerConnection.SignalingState.HAVE_REMOTE_OFFER) {
            sendAnswer()
        }
    }

    suspend fun stats(): RTCStatsReport = peer.awaitStats()

    fun close() {
        audio.stop()
        video.release()
        peer.close()
        peer.dispose()
    }

    private suspend fun acceptOffer(sdp: String) = negotiating.withLock {
        if (peer.signalingState() == PeerConnection.SignalingState.HAVE_LOCAL_OFFER) {
            if (options.role == CallRole.Caller) return@withLock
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
        audio.start()
        val answer = peer.awaitAnswer().withOpusProtection()
        peer.awaitLocalDescription(answer)
        signalling.send(SignalMessage.Answer(answer.description))
    }

    private suspend fun negotiate() = negotiating.withLock {
        val mayOffer = accepted && peer.signalingState() == PeerConnection.SignalingState.STABLE
        if (!mayOffer) return@withLock
        val offer = peer.awaitOffer().withOpusProtection()
        peer.awaitLocalDescription(offer)
        signalling.send(SignalMessage.Offer(offer.description))
    }

    private inner class Observer : PeerObserver() {
        private var connectedOnce = false

        override fun onIceCandidate(candidate: IceCandidate) {
            val message = SignalMessage.Candidate(
                candidate.sdpMid,
                candidate.sdpMLineIndex,
                candidate.sdp
            )
            scope.launch { negotiating.withLock { signalling.send(message) } }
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
