package app.chirkut.qr

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BinaryBitmap
import com.google.zxing.LuminanceSource
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.util.concurrent.atomic.AtomicBoolean

/** Looks for a QR code in each camera frame and reports the first one it reads. */
internal class QrAnalyzer(private val onFound: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val reported = AtomicBoolean(false)

    override fun analyze(image: ImageProxy) {
        image.use {
            val text = decodeQr(it.brightness())
            if (text != null && reported.compareAndSet(false, true)) onFound(text)
        }
    }
}

/** Reads a QR code from the brightness of one frame; null when the frame holds none. */
internal fun decodeQr(source: LuminanceSource): String? {
    try {
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    } catch (ignored: ReaderException) {
        // Most frames show no code yet. That is not a failure.
        return null
    }
}

// The first plane of a camera frame is its brightness. A row can be padded beyond the width.
private fun ImageProxy.brightness(): LuminanceSource {
    val plane = planes[0]
    val bytes = ByteArray(plane.buffer.remaining())
    plane.buffer.get(bytes)
    return PlanarYUVLuminanceSource(bytes, plane.rowStride, height, 0, 0, width, height, false)
}
