package app.chirkut.ui.conversation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.media.openWithAnotherApp
import app.chirkut.media.shareFile
import app.chirkut.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.launch

private const val ANY_TYPE = "*/*"

/**
 * The actions on a file in a chat. They appear once the file is on this phone: at once for
 * a file this phone sent, after the download for a received one. A sample file has none.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileSheet(content: FileContent, state: ConversationState) {
    val file = rememberOpenedFile(state, content.file, content.remote)
    ModalBottomSheet(onDismissRequest = { state.fileToOpen = null }) {
        Text(
            text = content.name,
            modifier = Modifier.padding(horizontal = Spacing.dp16),
            style = MaterialTheme.typography.titleMedium
        )
        file?.let { FileActions(it, state) }
    }
}

@Composable
private fun FileActions(file: File, state: ConversationState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val save = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ANY_TYPE)
    ) { uri -> uri?.let { scope.launch { state.saveFile(context, file, it) } } }
    FileAction(R.string.conversation_open_with) {
        if (!openWithAnotherApp(context, file)) state.notice = R.string.media_no_app
        state.fileToOpen = null
    }
    FileAction(R.string.conversation_save_to_phone) {
        save.launch(file.name)
        state.fileToOpen = null
    }
    FileAction(R.string.conversation_share) {
        if (!shareFile(context, file)) state.notice = R.string.media_no_app
        state.fileToOpen = null
    }
}

@Composable
private fun FileAction(@StringRes label: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
