package app.chirkut.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.chirkut.messaging.personOfChat
import app.chirkut.messaging.sendReadMark
import app.chirkut.ui.chats.RefreshWhileShown
import app.chirkut.ui.start.rememberCommunityService
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Keeps a real chat up to date while it is on screen: shows what the ChatService stores,
 * checks the mailbox and marks what the others wrote as seen. With Read marks off, the
 * others are not told, and two ticks never turn to read.
 */
@Composable
fun LiveEffects(state: ConversationState) {
    val link = state.link ?: return
    val context = LocalContext.current
    val readMarksFlow = remember(link) { link.settings.settings.map { it.readMarks } }
    val readMarks by readMarksFlow.collectAsState(initial = null)
    val marksOn = readMarks ?: return
    RefreshWhileShown(link.service)
    LaunchedEffect(link, marksOn) {
        link.service.conversation(link.chatId).collect { stored ->
            val shown = stored.toChatMessages(link.service, context)
            state.showMessages(if (marksOn) shown else shown.map(::withoutReadMark))
        }
    }
    val history = rememberCommunityService().database.callHistory()
    LaunchedEffect(link, history) {
        val person = link.service.personOfChat(link.chatId) ?: return@LaunchedEffect
        history.observeWith(person).collect { calls ->
            state.calls = calls
            history.markSeen(person)
        }
    }
    LaunchedEffect(state.messages.size, marksOn) {
        val newest = link.service.markSeen(link.chatId)
        // markSeen records the mark as given, so a send cut off by the next message would
        // never be repeated: once started, it finishes.
        if (newest != null && marksOn) {
            withContext(NonCancellable) { link.service.sendReadMark(link.chatId, newest) }
        }
    }
}

private fun withoutReadMark(message: ChatMessage): ChatMessage =
    if (message.delivery == Delivery.Read) message.copy(delivery = Delivery.Delivered) else message
