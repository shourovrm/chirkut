package app.chirkut.ui.call

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import app.chirkut.R
import app.chirkut.ui.theme.callColors

/**
 * The logo's four petals in the watermark tone, with the centre cut out in [ground] so
 * that [content] sits in a clear space. The whole shape stays inside its box.
 */
@Composable
fun Watermark(
    modifier: Modifier = Modifier,
    ground: Color = callColors().ground,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.logo_outline),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(callColors().watermark)
        )
        Image(
            painter = painterResource(R.drawable.logo_centre),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(ground)
        )
        content()
    }
}
