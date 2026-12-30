package app.chirkut.ui.chats

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.messaging.CHAT_FILES
import app.chirkut.messaging.deleteChat
import app.chirkut.messaging.setMuted
import app.chirkut.ui.conversation.BarIconButton
import app.chirkut.ui.conversation.changeForOthers
import java.io.File
import kotlinx.coroutines.launch

/** Stands in for the app bar while chats are selected: what can be done with them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatSelectionBar(selection: ChatSelection, listed: List<JoinedCommunity>) {
    val chosen = rememberCommunityChats(listed).merged()
        .filter { it.item.openId in selection.ids }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    BackHandler(onBack = selection::clear)
    TopAppBar(
        title = { Text(selection.ids.size.toString()) },
        navigationIcon = {
            BarIconButton(R.drawable.ic_close, R.string.conversation_close, selection::clear)
        },
        actions = {
            // It unmutes only when every picked chat is muted already.
            val mute = chosen.any { !it.item.row.facts.muted }
            val muteLabel = if (mute) R.string.settings_mute else R.string.chats_unmute
            val muteIcon =
                if (mute) R.drawable.ic_notifications_off else R.drawable.ic_notifications
            BarIconButton(muteIcon, muteLabel) {
                scope.launch {
                    setMuted(context, chosen, mute)
                    selection.clear()
                }
            }
            DeleteButton { asking = true }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
    if (!asking) return
    // The scope is the bar's, not the dialog's, which goes as soon as it is answered.
    DeleteQuestion(chosen) { confirmed ->
        asking = false
        scope.launch { asking = remove(context, selection, confirmed) }
    }
}

@Composable
private fun DeleteButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_delete),
            contentDescription = stringResource(R.string.conversation_delete),
            tint = MaterialTheme.colorScheme.error
        )
    }
}

private suspend fun setMuted(context: Context, chats: List<CommunityChat>, mute: Boolean) {
    for (chat in chats) chat.community.chats?.setMuted(chat.item.openId, mute)
    val done = if (mute) R.string.chats_muted else R.string.chats_unmuted
    Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
}

/** True when chats are still picked and not asked about yet, such as a second group. */
private suspend fun remove(
    context: Context,
    selection: ChatSelection,
    chats: List<CommunityChat>
): Boolean {
    if (chats.isEmpty() || !delete(context, chats)) return false
    selection.remove(chats.map { it.item.openId })
    return selection.active
}

// False when it failed: a group whose others cannot be told stays.
private suspend fun delete(context: Context, chats: List<CommunityChat>): Boolean =
    changeForOthers(context, R.string.phone_error_failed) {
        val folder = File(context.filesDir, CHAT_FILES)
        for (chat in chats) chat.community.chats?.deleteChat(chat.item.row, folder)
    }
