package app.chirkut.call

import android.util.Log
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpSender

private const val TAG = "LocalAudio"
private const val AUDIO_TRACK_ID = "audio"
const val CALL_STREAM_ID = "call"

/** The voice we send: the microphone, its clean-up filters and its bitrate limit. */
class LocalAudio(
    private val factory: PeerConnectionFactory,
    private val peer: PeerConnection
) {
    private var source: AudioSource? = null
    private var track: AudioTrack? = null
    private var sender: RtpSender? = null
    private var bitrateLimit: Int? = null

    fun start() {
        if (sender != null) return
        val audioSource = factory.createAudioSource(cleanSoundConstraints())
        val audioTrack = factory.createAudioTrack(AUDIO_TRACK_ID, audioSource)
        source = audioSource
        track = audioTrack
        sender = peer.addTrack(audioTrack, listOf(CALL_STREAM_ID))
        applyBitrateLimit()
    }

    fun setMuted(muted: Boolean) {
        track?.setEnabled(!muted)
    }

    /** Sets the most bits per second the voice may use, as soon as there is a sender. */
    fun limitBitrate(bitsPerSecond: Int) {
        bitrateLimit = bitsPerSecond
        applyBitrateLimit()
    }

    fun stop() {
        track?.dispose()
        source?.dispose()
    }

    private fun applyBitrateLimit() {
        val audioSender = sender ?: return
        val limit = bitrateLimit ?: return
        val parameters = audioSender.parameters
        for (encoding in parameters.encodings) {
            encoding.maxBitrateBps = limit
        }
        if (!audioSender.setParameters(parameters)) {
            Log.w(TAG, "The audio bitrate limit was not accepted")
        }
    }
}

// Echo, noise and uneven volume: WebRTC's own filters, switched on for every call.
private fun cleanSoundConstraints() = MediaConstraints().apply {
    mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
    mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
    mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
    mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
}
