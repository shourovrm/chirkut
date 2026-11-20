package app.chirkut.call

import android.util.Log
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.PeerConnection
import org.webrtc.RtpParameters
import org.webrtc.RtpSender
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

private const val TAG = "LocalVideo"
private const val VIDEO_TRACK_ID = "video"
private const val CAPTURE_THREAD = "capture"

/** The picture we send: the front camera, and how it gives way when the network is weak. */
class LocalVideo(private val media: CallMedia, private val peer: PeerConnection) {
    private var capturer: CameraVideoCapturer? = null
    private var textureHelper: SurfaceTextureHelper? = null
    private var source: VideoSource? = null
    private var track: VideoTrack? = null
    private var sender: RtpSender? = null

    fun start(quality: VideoQuality) {
        if (sender != null) return
        val cameraCapturer = frontCamera()
        val helper = SurfaceTextureHelper.create(CAPTURE_THREAD, media.eglBase.eglBaseContext)
        val videoSource = media.factory.createVideoSource(cameraCapturer.isScreencast)
        cameraCapturer.initialize(helper, media.context, videoSource.capturerObserver)
        cameraCapturer.startCapture(quality.width, quality.height, quality.framesPerSecond)
        val videoTrack = media.factory.createVideoTrack(VIDEO_TRACK_ID, videoSource)
        capturer = cameraCapturer
        textureHelper = helper
        source = videoSource
        track = videoTrack
        sender = peer.addTrack(videoTrack, listOf(CALL_STREAM_ID)).also { limit(it, quality) }
    }

    fun switchCamera() {
        capturer?.switchCamera(null)
    }

    fun stop() {
        capturer?.stopCapture()
        capturer?.dispose()
        track?.dispose()
        source?.dispose()
        textureHelper?.dispose()
    }

    private fun frontCamera(): CameraVideoCapturer {
        val enumerator = Camera2Enumerator(media.context)
        val name = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
            ?: enumerator.deviceNames.firstOrNull()
            ?: error("This phone has no camera")
        return requireNotNull(enumerator.createCapturer(name, null)) {
            "The camera $name could not be opened"
        }
    }

    private fun limit(videoSender: RtpSender, quality: VideoQuality) {
        val parameters = videoSender.parameters
        // When the network is weak the picture shrinks first, so the voice is never the loss.
        parameters.degradationPreference =
            RtpParameters.DegradationPreference.MAINTAIN_FRAMERATE
        for (encoding in parameters.encodings) {
            encoding.maxBitrateBps = quality.maxBitrate
        }
        if (!videoSender.setParameters(parameters)) {
            Log.w(TAG, "The video limits were not accepted")
        }
    }
}
