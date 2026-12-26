package app.chirkut.call

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

private const val TAG = "LocalVideo"
private const val VIDEO_TRACK_ID = "video"
private const val CAPTURE_THREAD = "capture"

/** The phone has no camera to send a picture from. */
class CameraUnavailableException(message: String) : Exception(message)

/** The picture we send: the front camera at first, one track for every person in the call. */
class LocalVideo(private val media: CallMedia) {
    private var capturer: CameraVideoCapturer? = null
    private var textureHelper: SurfaceTextureHelper? = null
    private var source: VideoSource? = null
    private var videoTrack: VideoTrack? = null
    private val current = MutableStateFlow<VideoTrack?>(null)

    /** Our own picture, while we send one. */
    val track: StateFlow<VideoTrack?> = current.asStateFlow()

    private val front = MutableStateFlow(true)

    /** Whether the picture comes from the front camera. */
    val fromFrontCamera: StateFlow<Boolean> = front.asStateFlow()

    /** Starts the camera, or gives the picture it already sends. */
    fun start(quality: VideoQuality): VideoTrack {
        videoTrack?.let { return it }
        val cameraCapturer = frontCamera()
        val helper = SurfaceTextureHelper.create(CAPTURE_THREAD, media.eglBase.eglBaseContext)
        val videoSource = media.factory.createVideoSource(cameraCapturer.isScreencast)
        cameraCapturer.initialize(helper, media.context, videoSource.capturerObserver)
        cameraCapturer.startCapture(quality.width, quality.height, quality.framesPerSecond)
        val newTrack = media.factory.createVideoTrack(VIDEO_TRACK_ID, videoSource)
        capturer = cameraCapturer
        textureHelper = helper
        source = videoSource
        videoTrack = newTrack
        current.value = newTrack
        return newTrack
    }

    fun switchCamera() {
        capturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                front.value = isFrontCamera
            }

            override fun onCameraSwitchError(error: String) {
                Log.w(TAG, "The camera was not switched: $error")
            }
        })
    }

    /** Lets the camera go. A picture on screen is told first, so it stops drawing it. */
    fun release() {
        current.value = null
        capturer?.stopCapture()
        capturer?.dispose()
        videoTrack?.dispose()
        source?.dispose()
        textureHelper?.dispose()
        capturer = null
        videoTrack = null
        source = null
        textureHelper = null
    }

    private fun frontCamera(): CameraVideoCapturer {
        val enumerator = Camera2Enumerator(media.context)
        val name = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
            ?: enumerator.deviceNames.firstOrNull()
            ?: throw CameraUnavailableException("This phone has no camera")
        front.value = enumerator.isFrontFacing(name)
        return requireNotNull(enumerator.createCapturer(name, null)) {
            "The camera $name could not be opened"
        }
    }
}
