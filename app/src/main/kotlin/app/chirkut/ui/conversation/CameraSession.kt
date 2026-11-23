package app.chirkut.ui.conversation

import android.Manifest
import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.video.AudioConfig
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.chirkut.R
import java.io.File
import kotlinx.coroutines.launch

private const val TAG = "CameraSession"

/** The in-app camera while it is open: the mode, the lens and the video being recorded. */
class CameraSession(private val context: Context, private val state: ConversationState) {
    val controller = LifecycleCameraController(context)
    var mode by mutableStateOf(Capture.Photo)
        private set
    var recording by mutableStateOf<Recording?>(null)
        private set

    init {
        controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
    }

    fun switchTo(capture: Capture) {
        if (recording != null) return
        mode = capture
        val useCase = if (capture == Capture.Photo) {
            CameraController.IMAGE_CAPTURE
        } else {
            CameraController.VIDEO_CAPTURE
        }
        controller.setEnabledUseCases(useCase)
    }

    fun flip() {
        controller.cameraSelector =
            if (controller.cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
    }

    /** Takes the photo, or starts or ends the video. */
    fun shutter() {
        when {
            mode == Capture.Photo -> takePhoto()
            recording == null -> startVideo()
            else -> recording?.stop()
        }
    }

    /** Ends a video being recorded without sending it. */
    fun close() {
        recording?.let {
            discard = true
            it.stop()
        }
        state.usingCamera = false
    }

    // Set when the camera closes during a recording: the finished file is thrown away.
    private var discard = false

    private fun takePhoto() {
        val file = newCaptureFile(context, Capture.Photo)
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        controller.takePicture(
            options,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) =
                    captured(file, Capture.Photo)

                override fun onError(exception: ImageCaptureException) = failed(file, exception)
            }
        )
    }

    private fun startVideo() {
        val file = newCaptureFile(context, Capture.Video)
        // Without the microphone the video is recorded silent.
        val audio = if (isAllowed(context, Manifest.permission.RECORD_AUDIO)) {
            AudioConfig.create(true)
        } else {
            AudioConfig.AUDIO_DISABLED
        }
        recording = controller.startRecording(
            FileOutputOptions.Builder(file).build(),
            audio,
            ContextCompat.getMainExecutor(context)
        ) { event -> if (event is VideoRecordEvent.Finalize) finished(file, event) }
    }

    private fun finished(file: File, event: VideoRecordEvent.Finalize) {
        recording = null
        when {
            discard -> file.delete()
            event.hasError() -> failed(file, event.cause ?: IllegalStateException("video failed"))
            else -> captured(file, Capture.Video)
        }
    }

    private fun captured(file: File, capture: Capture) {
        state.usingCamera = false
        // The chat's scope: the camera leaves the screen before the file is added.
        state.scope.launch { state.addCapture(context, file, capture) }
    }

    private fun failed(file: File, cause: Throwable) {
        Log.w(TAG, "the camera could not save", cause)
        file.delete()
        state.notice = R.string.media_add_failed
    }
}
