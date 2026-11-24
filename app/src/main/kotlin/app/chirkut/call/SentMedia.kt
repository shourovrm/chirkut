package app.chirkut.call

import android.util.Log
import org.webrtc.AudioTrack
import org.webrtc.PeerConnection
import org.webrtc.RtpParameters
import org.webrtc.RtpSender
import org.webrtc.VideoTrack

private const val TAG = "SentMedia"

/** What one connection sends: our voice and our picture, each with its bitrate limit. */
class SentMedia(private val peer: PeerConnection) {
    private var voiceSender: RtpSender? = null
    private var voiceLimit: Int? = null
    private var pictureSender: RtpSender? = null

    fun sendVoice(voice: AudioTrack) {
        if (voiceSender != null) return
        val sender = peer.addTrack(voice, listOf(CALL_STREAM_ID))
        voiceSender = sender
        voiceLimit?.let { limitVoice(sender, it) }
    }

    /** Sets the most bits per second the voice may use, as soon as there is a sender. */
    fun limitAudio(bitsPerSecond: Int) {
        voiceLimit = bitsPerSecond
        voiceSender?.let { limitVoice(it, bitsPerSecond) }
    }

    fun sendVideo(picture: VideoTrack, bitsPerSecond: Int) {
        if (pictureSender != null) return
        pictureSender = peer.addTrack(picture, listOf(CALL_STREAM_ID))
        limitVideo(bitsPerSecond)
    }

    fun stopVideo() {
        pictureSender?.let { peer.removeTrack(it) }
        pictureSender = null
    }

    fun limitVideo(bitsPerSecond: Int) {
        pictureSender?.let { limitPicture(it, bitsPerSecond) }
    }
}

private fun limitVoice(sender: RtpSender, bitsPerSecond: Int) {
    val parameters = sender.parameters
    for (encoding in parameters.encodings) {
        encoding.maxBitrateBps = bitsPerSecond
    }
    if (!sender.setParameters(parameters)) {
        Log.w(TAG, "The audio bitrate limit was not accepted")
    }
}

private fun limitPicture(sender: RtpSender, bitsPerSecond: Int) {
    val parameters = sender.parameters
    // When the network is weak the picture shrinks first, so the voice is never the loss.
    parameters.degradationPreference = RtpParameters.DegradationPreference.MAINTAIN_FRAMERATE
    for (encoding in parameters.encodings) {
        encoding.maxBitrateBps = bitsPerSecond
    }
    if (!sender.setParameters(parameters)) {
        Log.w(TAG, "The video limits were not accepted")
    }
}
