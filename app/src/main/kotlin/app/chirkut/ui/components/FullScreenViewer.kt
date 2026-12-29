package app.chirkut.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

private const val SCRIM_ALPHA = 0.5f

/** Keeps the white controls readable over a light picture. */
val ViewerScrim = Color.Black.copy(alpha = SCRIM_ALPHA)

/**
 * A picture or a video alone on a black screen, with Back above it. Share stands beside it
 * unless [onShare] is null, as for the photo of a person.
 */
@Composable
fun FullScreenViewer(
    onClose: () -> Unit,
    onShare: (() -> Unit)?,
    content: @Composable BoxScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            content()
            ViewerBar(onClose, onShare)
        }
    }
}

@Composable
private fun BoxScope.ViewerBar(onClose: () -> Unit, onShare: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(ViewerScrim)
            .statusBarsPadding()
            .padding(Spacing.dp4),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ViewerButton(R.drawable.ic_arrow_back, R.string.action_back, onClose)
        if (onShare != null) {
            ViewerButton(R.drawable.ic_share, R.string.conversation_share, onShare)
        }
    }
}

@Composable
fun ViewerButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), stringResource(label), tint = Color.White)
    }
}
