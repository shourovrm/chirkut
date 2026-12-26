package app.chirkut.ui.conversation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.ChirkutApplication
import app.chirkut.appearance.ChatSkin
import app.chirkut.appearance.skinOf
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.skins
import app.chirkut.settings.SettingsRepository
import app.chirkut.storage.ChatKind
import app.chirkut.ui.call.LIVE_CALL_ROUTE
import app.chirkut.ui.chats.ChatList
import app.chirkut.ui.chats.toSummary

private const val CHAT_ID = "chatId"
private const val DISAPPEAR_AFTER = "disappearAfter"

/**
 * The route of one chat. The chat id is the id of a real chat, or the chat's name for the
 * sample chats shown while no community has been joined.
 */
const val CONVERSATION_ROUTE = "conversation/{$CHAT_ID}"
const val DISAPPEARING_ROUTE = "disappearing_messages"
private const val ADD_PEOPLE_ROUTE = "add_people/{$CHAT_ID}"
private const val CHAT_SKIN_ROUTE = "chat_skin/{$CHAT_ID}"

fun conversationRoute(chatId: String): String = "conversation/${Uri.encode(chatId)}"

fun NavGraphBuilder.conversationScreens(navController: NavHostController) {
    composable(CONVERSATION_ROUTE) { entry -> ConversationDestination(entry, navController) }
    composable(DISAPPEARING_ROUTE) { DisappearingDestination(navController) }
    composable(ADD_PEOPLE_ROUTE) { entry ->
        val chatId = requireNotNull(entry.arguments?.getString(CHAT_ID)) { "route has no chat id" }
        AddPeopleDestination(chatId, navController)
    }
    composable(CHAT_SKIN_ROUTE) { entry ->
        val chatId = requireNotNull(entry.arguments?.getString(CHAT_ID)) { "route has no chat id" }
        ChatSkinDestination(chatId, navController)
    }
}

@Composable
private fun ConversationDestination(entry: NavBackStackEntry, navController: NavHostController) {
    val chatId = requireNotNull(entry.arguments?.getString(CHAT_ID)) { "route has no chat id" }
    val service = remember { ChatServices.current }
    val database = (LocalContext.current.applicationContext as ChirkutApplication).database
    if (service == null) {
        SampleDestination(chatId, entry, navController)
    } else {
        val settings = remember { SettingsRepository(database.settings()) }
        LiveDestination(ChatLink(service, chatId, settings), entry, navController)
    }
}

// The picker hands its choice back through the conversation's saved state.
@Composable
private fun SampleDestination(
    chatId: String,
    entry: NavBackStackEntry,
    navController: NavHostController
) {
    val saved by entry.savedStateHandle
        .getStateFlow(DISAPPEAR_AFTER, DisappearAfter.Week.name)
        .collectAsState()
    val actions = chatBarActions(navController) { navController.navigate(DISAPPEARING_ROUTE) }
    val opened = OpenChat(ChatList.named(chatId), ChatList.memberCount(chatId), link = null)
    ConversationScreen(opened, ChatChoices(DisappearAfter.valueOf(saved), skin = null), actions)
}

// A real chat keeps its disappear time in the database. The picker is given the stored
// choice, and what it hands back is written to the database.
@Composable
private fun LiveDestination(
    link: ChatLink,
    entry: NavBackStackEntry,
    navController: NavHostController
) {
    val context = LocalContext.current
    val rows by remember(link) { link.service.chatList() }.collectAsState(initial = emptyList())
    val row = rows.firstOrNull { it.id == link.chatId } ?: return
    val stored = DisappearAfter.fromMillis(row.facts.disappearAfterMillis)
    val picked by entry.savedStateHandle.getStateFlow<String?>(DISAPPEAR_AFTER, null)
        .collectAsState()
    LaunchedEffect(picked) {
        picked?.let { link.service.setDisappear(link.chatId, DisappearAfter.valueOf(it).millis) }
    }
    val guest = rememberGuestChat(link)
    val actions = chatBarActions(navController, rememberChatCall(link)) {
        entry.savedStateHandle[DISAPPEAR_AFTER] = stored.name
        navController.navigate(DISAPPEARING_ROUTE)
    }.copy(
        onAddPeople = addPeopleAction(navController, link, row.kind),
        onChatSkin = { navController.navigate("chat_skin/${Uri.encode(link.chatId)}") },
        onRemoveContact = rememberRemoveContact(link) { navController.popBackStack() },
        onEndGuestChat = rememberEndGuestChat(guest, row.title)
    )
    val count = if (row.kind == ChatKind.Group ||
        row.kind == ChatKind.Announcements
    ) {
        row.facts.memberCount
    } else {
        null
    }
    val opened = OpenChat(
        row.toSummary(context),
        count,
        link,
        selfChat = row.kind == ChatKind.Self,
        note = guestNote(guest)
    )
    ConversationScreen(opened, ChatChoices(stored, rememberSkin(link)), actions)
}

// The skin is known once both the chat's choices and the phone's settings have been read.
@Composable
private fun rememberSkin(link: ChatLink): ChatSkin? {
    val chosen by remember(link) { link.service.skins(link.chatId) }
        .collectAsState(initial = null)
    val settings by remember(link) { link.settings.settings }.collectAsState(initial = null)
    val ids = chosen
    val loaded = settings
    return if (ids == null || loaded == null) null else skinOf(ids, loaded.ownSkin)
}

// Only a group takes more people; the announcements chat has every member already.
private fun addPeopleAction(
    navController: NavHostController,
    link: ChatLink,
    kind: ChatKind
): (() -> Unit)? {
    if (kind != ChatKind.Group) return null
    return { navController.navigate("add_people/${Uri.encode(link.chatId)}") }
}

// call takes whether video is wanted. The sample chats have nobody to call.
private fun chatBarActions(
    navController: NavHostController,
    call: (Boolean) -> Unit = {},
    onDisappearing: () -> Unit
) = ChatBarActions(
    onBack = { navController.popBackStack() },
    onVideoCall = { call(true) },
    onCall = { call(false) },
    onDisappearing = onDisappearing,
    onReturnToCall = { navController.navigate(LIVE_CALL_ROUTE) { launchSingleTop = true } }
)

@Composable
private fun DisappearingDestination(navController: NavHostController) {
    val handle = remember {
        requireNotNull(navController.previousBackStackEntry) { "picker opened without a chat" }
            .savedStateHandle
    }
    val saved by handle.getStateFlow(DISAPPEAR_AFTER, DisappearAfter.Week.name).collectAsState()
    DisappearingMessagesScreen(
        selected = DisappearAfter.valueOf(saved),
        onSelect = { option ->
            handle[DISAPPEAR_AFTER] = option.name
            navController.popBackStack()
        },
        onBack = { navController.popBackStack() }
    )
}
