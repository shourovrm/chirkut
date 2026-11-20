package app.chirkut.ui.conversation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import kotlinx.coroutines.launch

private const val ANY_FILE = "*/*"

/** The attach sheet (Photo, File, Poll) and the poll editor, when one is showing. */
@Composable
fun AttachSheets(state: ConversationState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { scope.launch { state.addPhoto(context, it) } } }
    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { scope.launch { state.addFile(context, it) } } }
    if (state.attaching) {
        AttachSheet(
            state,
            onPhoto = {
                pickPhoto.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onFile = { pickFile.launch(arrayOf(ANY_FILE)) }
        )
    }
    if (state.writingPoll) {
        PollEditor(
            onSend = {
                state.append(it)
                state.writingPoll = false
            },
            onDismiss = { state.writingPoll = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachSheet(state: ConversationState, onPhoto: () -> Unit, onFile: () -> Unit) {
    ModalBottomSheet(onDismissRequest = { state.attaching = false }) {
        AttachOption(R.drawable.ic_image, R.string.media_photo) {
            state.attaching = false
            onPhoto()
        }
        AttachOption(R.drawable.ic_description, R.string.media_file) {
            state.attaching = false
            onFile()
        }
        AttachOption(R.drawable.ic_ballot, R.string.media_poll) {
            state.attaching = false
            state.writingPoll = true
        }
    }
}

@Composable
private fun AttachOption(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
