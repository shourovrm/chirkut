package app.chirkut.call

import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.RtpTransceiver.RtpTransceiverDirection

/** Whether one connection takes the picture the other person offers. */
class TheirPicture(private val peer: PeerConnection) {
    /** Stops taking it, so that the other phone no longer sends it here. */
    fun refuse() = turn(RtpTransceiverDirection.RECV_ONLY, RtpTransceiverDirection.INACTIVE)

    /** Takes it again after [refuse]. */
    fun take() = turn(RtpTransceiverDirection.INACTIVE, RtpTransceiverDirection.RECV_ONLY)

    private fun turn(from: RtpTransceiverDirection, to: RtpTransceiverDirection) {
        for (transceiver in peer.transceivers) {
            val isPicture = transceiver.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO
            if (isPicture && transceiver.direction == from) transceiver.direction = to
        }
    }
}
