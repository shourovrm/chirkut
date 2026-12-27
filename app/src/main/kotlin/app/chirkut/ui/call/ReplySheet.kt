package app.chirkut.ui.call

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

private val replies = listOf(
    R.string.call_reply_later,
    R.string.call_reply_busy,
    R.string.call_reply_write
)

/** Short messages to send instead of answering; a tap declines the call and sends one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplySheet(onReply: (String) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.call_reply_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = Spacing.dp16)
        )
        for (reply in replies) {
            val text = stringResource(reply)
            ListItem(
                headlineContent = { Text(text) },
                modifier = Modifier.clickable { onReply(text) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
    }
}
