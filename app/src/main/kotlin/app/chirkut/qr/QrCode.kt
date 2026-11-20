package app.chirkut.qr

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * A QR code for [content]. Scanners need dark modules on a light ground, so the colours do
 * not follow the theme.
 */
@Composable
fun QrCode(content: String, modifier: Modifier = Modifier) {
    val image = remember(content) { qrImage(content) }
    Image(
        bitmap = image,
        contentDescription = stringResource(R.string.people_qr_code),
        modifier = modifier.clip(MaterialTheme.shapes.large),
        filterQuality = FilterQuality.None
    )
}

private fun qrImage(content: String): ImageBitmap {
    val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
    // Width and height 0 ask for one pixel per module, with the quiet border around it.
    val modules = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
    val pixels = IntArray(modules.width * modules.height)
    for (y in 0 until modules.height) {
        for (x in 0 until modules.width) {
            pixels[y * modules.width + x] = if (modules[x, y]) Color.BLACK else Color.WHITE
        }
    }
    return Bitmap
        .createBitmap(pixels, modules.width, modules.height, Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}
