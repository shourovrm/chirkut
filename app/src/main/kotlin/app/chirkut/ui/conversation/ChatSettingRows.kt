package app.chirkut.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.setMuted
import app.chirkut.storage.ChatListRow
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.PageSwitchRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowValue
import kotlinx.coroutines.launch

/** Mute, and what [ChatLookRows] has: what a person sets for a chat with others. */
@Composable
fun ChatSettingRows(chat: ChatListRow, navController: NavHostController) {
    val service = ChatServices.current ?: return
    val scope = rememberCoroutineScope()
    val label = RowLabel(R.string.settings_mute, R.drawable.ic_notifications)
    PageSwitchRow(label, chat.facts.muted) { muted ->
        scope.launch { service.setMuted(chat.id, muted) }
    }
    ChatLookRows(chat, navController)
}

/** How long the messages of a chat stay, and its skin. */
@Composable
fun ChatLookRows(chat: ChatListRow, navController: NavHostController) {
    val after = DisappearAfter.fromMillis(chat.facts.disappearAfterMillis)
    PageRow(
        RowLabel(R.string.conversation_disappearing_title, R.drawable.ic_timer),
        onClick = { navController.navigate(disappearingRoute(chat.id)) },
        end = { RowValue(stringResource(after.label)) }
    )
    PageRow(
        RowLabel(R.string.skin_chat_title, R.drawable.ic_palette),
        onClick = { navController.navigate(chatSkinRoute(chat.id)) }
    )
}

@Composable
private fun rememberChats(): List<ChatListRow> {
    val service = ChatServices.current ?: return emptyList()
    val chats by remember(service) { service.chatList() }.collectAsState(initial = emptyList())
    return chats
}

/** The chat with this id, or null while it is being read or when it is gone. */
@Composable
fun rememberChatRow(chatId: String): ChatListRow? = rememberChats().firstOrNull { it.id == chatId }

/** The chat with the person who has this member key, as hex, or null when there is none. */
@Composable
fun rememberChatWith(personKey: String): ChatListRow? =
    rememberChats().firstOrNull { it.facts.personKey == personKey }
