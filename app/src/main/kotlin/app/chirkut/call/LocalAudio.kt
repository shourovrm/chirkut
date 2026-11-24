package app.chirkut.call

import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnectionFactory

private const val AUDIO_TRACK_ID = "audio"
const val CALL_STREAM_ID = "call"

/** The voice we send: the microphone and its clean-up filters, one track for every person. */
class LocalAudio(private val factory: PeerConnectionFactory) {
    private var source: AudioSource? = null
    private var audioTrack: AudioTrack? = null

    /** The voice, made the first time it is asked for. */
    @Synchronized
    fun track(): AudioTrack {
        audioTrack?.let { return it }
        val audioSource = factory.createAudioSource(cleanSoundConstraints())
        val newTrack = factory.createAudioTrack(AUDIO_TRACK_ID, audioSource)
        source = audioSource
        audioTrack = newTrack
        return newTrack
    }

    fun setMuted(muted: Boolean) {
        audioTrack?.setEnabled(!muted)
    }

    fun stop() {
        audioTrack?.dispose()
        source?.dispose()
    }
}

// Echo, noise and uneven volume: WebRTC's own filters, switched on for every call.
private fun cleanSoundConstraints() = MediaConstraints().apply {
    mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
    mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
    mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
    mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
}
