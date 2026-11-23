package app.chirkut.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import app.chirkut.ui.theme.AvatarColors
import app.chirkut.ui.theme.Sizes

/** A photo, clipped to the shape of the initials block. */
@Composable
fun AvatarPhoto(photo: ImageBitmap, size: Dp = Sizes.avatar) {
    Image(
        bitmap = photo,
        contentDescription = null,
        modifier = Modifier.size(size).clip(MaterialTheme.shapes.medium),
        contentScale = ContentScale.Crop
    )
}

/** The block shown for a person or group that has no photo. */
@Composable
fun Avatar(initials: String, colorIndex: Int, size: Dp = Sizes.avatar) {
    Box(
        modifier = Modifier
            .size(size)
            .background(AvatarColors[colorIndex % AvatarColors.size], MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        val style = if (size >= Sizes.largeAvatar) {
            MaterialTheme.typography.headlineLarge
        } else {
            MaterialTheme.typography.titleMedium
        }
        Text(initials, style = style, color = Color.White)
    }
}
