package app.chirkut.ui.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.StoredAttachment
import app.chirkut.ui.theme.MediaSizes
import app.chirkut.ui.theme.Spacing

/** A picked photo waiting in the composer for its caption. */
@Composable
fun PhotoDraft(photo: StoredAttachment, onRemove: () -> Unit) {
    val widthPixels = with(LocalDensity.current) { MediaSizes.composerPreview.roundToPx() }
    val image = rememberPhoto(photo.file, widthPixels)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = stringResource(R.string.media_photo),
                modifier = Modifier
                    .size(MediaSizes.composerPreview)
                    .clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.media_remove_photo)
            )
        }
    }
}
