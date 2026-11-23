package app.chirkut.ui.conversation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.messaging.MessageInfo
import app.chirkut.messaging.messageInfo
import app.chirkut.ui.theme.Spacing

/**
 * Who has seen an own message, whose phone has it, and who has neither yet. With Read marks
 * off, those who have seen it are listed as having received it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageInfoSheet(messageId: String, state: ConversationState) {
    val link = state.link ?: return
    val readMarks by produceState<Boolean?>(null, link) {
        link.settings.settings.collect { value = it.readMarks }
    }
    val info by produceState<MessageInfo?>(null, messageId) {
        value = link.service.messageInfo(link.chatId, messageId)
    }
    val shown = info
    val marksOn = readMarks
    if (shown == null || marksOn == null) return
    ModalBottomSheet(onDismissRequest = { state.infoFor = null }) {
        Column(Modifier.padding(bottom = Spacing.dp24)) {
            if (marksOn) {
                InfoGroup(R.string.info_seen, shown.seen)
                InfoGroup(R.string.info_received, shown.received)
            } else {
                InfoGroup(R.string.info_received, shown.seen + shown.received)
            }
            InfoGroup(R.string.info_waiting, shown.waiting)
        }
    }
}

@Composable
private fun InfoGroup(@StringRes title: Int, names: List<String>) {
    if (names.isEmpty()) return
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
    for (name in names) {
        ListItem(
            headlineContent = { Text(name) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}
