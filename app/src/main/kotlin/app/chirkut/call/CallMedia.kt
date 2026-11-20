package app.chirkut.call

import android.content.Context
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.PeerConnectionFactory
import org.webrtc.audio.JavaAudioDeviceModule

/** The sound and picture machinery that one or more calls on this phone share. */
class CallMedia(context: Context) {
    val context: Context = context.applicationContext
    val eglBase: EglBase = EglBase.create()

    private val audioModule = buildAudioModule(this.context)
    val factory: PeerConnectionFactory = buildFactory()

    fun release() {
        factory.dispose()
        audioModule.release()
        eglBase.release()
    }

    private fun buildFactory(): PeerConnectionFactory {
        WebRtcLibrary.load(context)
        return PeerConnectionFactory.builder()
            .setAudioDeviceModule(audioModule)
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
    }
}

// Echo and noise: the phone's own chips do this best where they exist, and WebRTC falls back
// to its software versions where they do not.
private fun buildAudioModule(context: Context): JavaAudioDeviceModule =
    JavaAudioDeviceModule.builder(context)
        .setUseHardwareAcousticEchoCanceler(true)
        .setUseHardwareNoiseSuppressor(true)
        .createAudioDeviceModule()

private object WebRtcLibrary {
    private var loaded = false

    // The native library may only be set up once for the whole app.
    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        val options = PeerConnectionFactory.InitializationOptions.builder(context)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(options)
        loaded = true
    }
}
