package app.chirkut.call

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.SessionDescription

/**
 * The other end of a test call, inside the same phone. It only listens: it answers the
 * offer and plays what it hears, which is the caller's own voice a moment later.
 */
class LoopbackPeer(media: CallMedia, private val signalling: CallSignalling) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sending = Mutex()
    private val peer: PeerConnection = requireNotNull(
        media.factory.createPeerConnection(plainConfiguration(), Observer())
    ) { "The phone could not prepare a test call" }

    fun start() {
        scope.launch { signalling.incoming.collect { receive(it) } }
    }

    fun close() {
        scope.cancel()
        peer.close()
        peer.dispose()
    }

    private suspend fun receive(message: SignalMessage) {
        when (message) {
            is SignalMessage.Offer -> answer(message.sdp)
            is SignalMessage.Candidate -> peer.addIceCandidate(
                IceCandidate(message.sdpMid, message.sdpMLineIndex, message.sdp)
            )
            else -> Unit
        }
    }

    private suspend fun answer(offer: String) = sending.withLock {
        peer.awaitRemoteDescription(SessionDescription(SessionDescription.Type.OFFER, offer))
        val answer = peer.awaitAnswer()
        peer.awaitLocalDescription(answer)
        signalling.send(SignalMessage.Answer(answer.description))
    }

    private inner class Observer : PeerObserver() {
        // Held while the answer goes out, so a candidate never overtakes it.
        override fun onIceCandidate(candidate: IceCandidate) {
            val message = SignalMessage.Candidate(
                candidate.sdpMid,
                candidate.sdpMLineIndex,
                candidate.sdp
            )
            scope.launch { sending.withLock { signalling.send(message) } }
        }
    }
}

// Both ends are on this phone, so no outside address is needed.
private fun plainConfiguration() = PeerConnection.RTCConfiguration(emptyList()).apply {
    sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
}
