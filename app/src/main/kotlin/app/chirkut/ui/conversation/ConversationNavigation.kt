package app.chirkut.ui.conversation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.messaging.ChatServices
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatListRow
import app.chirkut.ui.call.LIVE_CALL_ROUTE
import app.chirkut.ui.chats.ChatList
import app.chirkut.ui.chats.toSummary
import app.chirkut.ui.goBack
import app.chirkut.ui.people.personRoute

private const val CHAT_ID = "chatId"

/**
 * The route of one chat. The chat id is the id of a real chat, or the chat's name for the
 * sample chats shown while no community has been joined.
 */
const val CONVERSATION_ROUTE = "conversation/{$CHAT_ID}"
private const val GROUP_ROUTE = "group/{$CHAT_ID}"
private const val NOTES_ROUTE = "notes/{$CHAT_ID}"
private const val DISAPPEARING_ROUTE = "disappearing_messages/{$CHAT_ID}"
private const val ADD_PEOPLE_ROUTE = "add_people/{$CHAT_ID}"
private const val CHAT_SKIN_ROUTE = "chat_skin/{$CHAT_ID}"

fun conversationRoute(chatId: String): String = "conversation/${Uri.encode(chatId)}"

internal fun disappearingRoute(chatId: String) = "disappearing_messages/$chatId"

internal fun addPeopleRoute(chatId: String) = "add_people/$chatId"

internal fun chatSkinRoute(chatId: String) = "chat_skin/$chatId"

fun NavGraphBuilder.conversationScreens(navController: NavHostController) {
    composable(CONVERSATION_ROUTE) { ConversationDestination(it.chatId(), navController) }
    composable(GROUP_ROUTE) { GroupScreen(it.chatId(), navController) }
    composable(NOTES_ROUTE) { NotesScreen(it.chatId(), navController) }
    composable(DISAPPEARING_ROUTE) { DisappearingDestination(it.chatId(), navController) }
    composable(ADD_PEOPLE_ROUTE) { AddPeopleDestination(it.chatId(), navController) }
    composable(CHAT_SKIN_ROUTE) { ChatSkinDestination(it.chatId(), navController) }
}

private fun NavBackStackEntry.chatId(): String =
    requireNotNull(arguments?.getString(CHAT_ID)) { "route has no chat id" }

@Composable
private fun ConversationDestination(chatId: String, navController: NavHostController) {
    val service = remember { ChatServices.current }
    if (service == null) {
        SampleDestination(chatId, navController)
    } else {
        LiveDestination(ChatLink(service, chatId, rememberSettings()), navController)
    }
}

@Composable
private fun SampleDestination(chatId: String, navController: NavHostController) {
    val opened = OpenChat(ChatList.named(chatId), ChatList.memberCount(chatId), link = null)
    val actions = chatBarActions(navController, call = {}, onOpenPage = null)
    ConversationScreen(opened, ChatChoices(DisappearAfter.Week, skin = null), actions)
}

@Composable
private fun LiveDestination(link: ChatLink, navController: NavHostController) {
    val chat = rememberChatRow(link.chatId) ?: return
    val hasMembers = chat.kind == ChatKind.Group || chat.kind == ChatKind.Announcements
    val opened = OpenChat(
        chat.toSummary(LocalContext.current),
        if (hasMembers) chat.facts.memberCount else null,
        link,
        selfChat = chat.kind == ChatKind.Self,
        note = guestNote(rememberGuestChat(chat.facts.personKey))
    )
    val after = DisappearAfter.fromMillis(chat.facts.disappearAfterMillis)
    val page = pageRoute(chat)
    val actions = chatBarActions(
        navController,
        rememberChatCall(link),
        onOpenPage = page?.let { { navController.navigate(it) } }
    )
    ConversationScreen(opened, ChatChoices(after, rememberSkin(link)), actions)
}

/** The page about a chat: of the person it is with, or of the group. */
private fun pageRoute(chat: ChatListRow): String? = when (chat.kind) {
    ChatKind.Person -> chat.facts.personKey?.let { personRoute(it) }
    ChatKind.Group -> "group/${chat.id}"
    ChatKind.Self -> "notes/${chat.id}"
    ChatKind.Announcements -> null
}

// call takes whether video is wanted. The sample chats have nobody to call.
private fun chatBarActions(
    navController: NavHostController,
    call: (Boolean) -> Unit,
    onOpenPage: (() -> Unit)?
) = ChatBarActions(
    onBack = { navController.goBack() },
    onVideoCall = { call(true) },
    onCall = { call(false) },
    onReturnToCall = { navController.navigate(LIVE_CALL_ROUTE) { launchSingleTop = true } },
    onOpenPage = onOpenPage
)
