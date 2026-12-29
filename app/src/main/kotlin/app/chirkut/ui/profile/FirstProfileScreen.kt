package app.chirkut.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.storage.OwnProfile
import app.chirkut.ui.components.AvatarPhoto
import app.chirkut.ui.start.StartButton
import app.chirkut.ui.start.StartField
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** The first screen after installing: the name, which is required, and a photo. */
@Composable
fun FirstProfileScreen(onChangeLanguage: () -> Unit, onContinue: (OwnProfile) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppNameRow(onChangeLanguage)
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall
            )
            PhotoButton(name.trim().take(1).uppercase(), rememberPhotoChoice())
            StartField(name, onChange = { name = it }, label = R.string.field_name)
            Spacer(Modifier.weight(2f))
            StartButton(
                label = R.string.action_continue,
                onClick = { onContinue(OwnProfile(name.trim(), about = "")) },
                enabled = name.isNotBlank()
            )
        }
    }
}

@Composable
private fun AppNameRow(onChangeLanguage: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(Spacing.dp64)
        )
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge
        )
        TextButton(onClick = onChangeLanguage) { Text(stringResource(R.string.start_language)) }
    }
}

// The photo, the first letter of the name or a figure, with a camera mark on its corner.
@Composable
private fun PhotoButton(initial: String, photo: PhotoChoice) {
    Box(Modifier.clickable(onClick = photo.choose)) {
        Box(Modifier.padding(Spacing.dp8)) {
            if (photo.image == null) {
                PhotoPlace(initial)
            } else {
                AvatarPhoto(photo.image, Sizes.largeAvatar)
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(Spacing.dp4, MaterialTheme.colorScheme.background)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_photo_camera),
                contentDescription = stringResource(R.string.people_add_photo),
                modifier = Modifier.padding(Spacing.dp8)
            )
        }
    }
}

@Composable
private fun PhotoPlace(initial: String) {
    Surface(
        modifier = Modifier.size(Sizes.largeAvatar),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (initial.isEmpty()) {
                Icon(
                    painter = painterResource(R.drawable.ic_person),
                    contentDescription = null,
                    modifier = Modifier.size(Spacing.dp40)
                )
            } else {
                Text(initial, style = MaterialTheme.typography.headlineLarge)
            }
        }
    }
}
