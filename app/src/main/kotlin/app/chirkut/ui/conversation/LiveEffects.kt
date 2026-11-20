package app.chirkut.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ui.chats.RefreshWhileShown

/**
 * Keeps a real chat up to date while it is on screen: shows what the ChatService stores,
 * checks the mailbox and tells the others what has been read.
 */
@Composable
fun LiveEffects(state: ConversationState) {
    val link = state.link ?: return
    val context = LocalContext.current
    RefreshWhileShown(link.service)
    LaunchedEffect(link) {
        link.service.conversation(link.chatId).collect { stored ->
            state.showMessages(stored.toChatMessages(link.service, context))
        }
    }
    LaunchedEffect(state.messages.size) { link.service.markRead(link.chatId) }
}
