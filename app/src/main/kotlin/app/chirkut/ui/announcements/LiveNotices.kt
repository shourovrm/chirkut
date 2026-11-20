package app.chirkut.ui.announcements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.Conversation
import app.chirkut.storage.ChatKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** The notices to show, newest first: the real ones when a ChatService exists. */
@Composable
fun rememberNoticeEntries(service: ChatService?): List<NoticeEntry> {
    val context = LocalContext.current
    if (service == null) {
        return NoticeBoard.notices.mapIndexed { index, notice ->
            NoticeEntry(chatId = "", id = index.toString(), notice = notice)
        }
    }
    val entries = produceState(emptyList<NoticeEntry>(), service) {
        val source = NoticeSource(service, context)
        combine(announcements(service), service.goingNotices()) { (chatId, conversation), going ->
            source.entries(chatId, conversation, going)
        }.collect { value = it }
    }
    return entries.value
}

/** The announcements chat and its conversation. Nothing until the chat exists. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun announcements(service: ChatService): Flow<Pair<String, Conversation>> =
    service.chatList()
        .map { rows -> rows.firstOrNull { it.kind == ChatKind.Announcements }?.id }
        .distinctUntilChanged()
        .flatMapLatest { chatId ->
            if (chatId == null) {
                emptyFlow()
            } else {
                service.conversation(chatId).map { chatId to it }
            }
        }
