package app.chirkut.ui.start

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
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
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

private const val AVATAR_COLOR = 0

/** The community's photo and name, asked for before it is created. */
@Composable
fun NameCommunityScreen(
    onBack: () -> Unit,
    onAddPhoto: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    StartScaffold(title = R.string.name_title, onBack = onBack) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Avatar(
                initials = name.trim().take(1).uppercase(),
                colorIndex = AVATAR_COLOR,
                size = Sizes.largeAvatar
            )
        }
        TextButton(onClick = onAddPhoto, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(painter = painterResource(R.drawable.ic_photo_camera), contentDescription = null)
            Spacer(Modifier.width(Spacing.dp8))
            Text(stringResource(R.string.name_action_add_photo))
        }
        StartField(name, onChange = { name = it }, label = R.string.field_name)
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.name_action_create,
            onClick = { onCreate(name.trim()) },
            enabled = name.isNotBlank()
        )
    }
}
