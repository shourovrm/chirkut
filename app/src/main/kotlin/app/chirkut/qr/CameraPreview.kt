package app.chirkut.qr

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/** The back camera, filling its space, calling [onFound] with the text of the first QR code. */
@Composable
internal fun CameraPreview(onFound: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFound by rememberUpdatedState(onFound)
    val previewView = remember { PreviewView(context) }
    DisposableEffect(lifecycleOwner) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val analyzer = QrAnalyzer { text -> mainExecutor.execute { currentOnFound(text) } }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            providerFuture.get().bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                previewOn(previewView),
                analysisBy(analysisExecutor, analyzer)
            )
        }, mainExecutor)
        onDispose {
            providerFuture.addListener({
                providerFuture.get().unbindAll()
                analysisExecutor.shutdown()
            }, mainExecutor)
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun previewOn(view: PreviewView): Preview =
    Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }

private fun analysisBy(executor: Executor, analyzer: QrAnalyzer): ImageAnalysis =
    ImageAnalysis.Builder()
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()
        .also { it.setAnalyzer(executor, analyzer) }
