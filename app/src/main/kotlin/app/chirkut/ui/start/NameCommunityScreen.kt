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
import app.chirkut.ui.profile.COMMUNITY_PHOTO_FILE
import app.chirkut.ui.profile.PhotoAvatar
import app.chirkut.ui.profile.rememberPhotoChoice
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** The community's photo and name, asked for before it is created. */
@Composable
fun NameCommunityScreen(onBack: () -> Unit, onCreate: (String) -> Unit, state: FormState) {
    val photo = rememberPhotoChoice(COMMUNITY_PHOTO_FILE)
    var name by rememberSaveable { mutableStateOf("") }
    StartScaffold(title = R.string.name_title, onBack = onBack) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PhotoAvatar(photo.image, name.trim().take(1).uppercase(), Sizes.largeAvatar)
        }
        TextButton(
            onClick = photo.choose,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Icon(painter = painterResource(R.drawable.ic_photo_camera), contentDescription = null)
            Spacer(Modifier.width(Spacing.dp8))
            Text(stringResource(R.string.name_action_add_photo))
        }
        StartField(name, onChange = { name = it }, label = R.string.field_name)
        state.problem?.let { ProblemLine(it) }
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.name_action_create,
            onClick = { onCreate(name.trim()) },
            enabled = name.isNotBlank() && !state.busy
        )
    }
}
