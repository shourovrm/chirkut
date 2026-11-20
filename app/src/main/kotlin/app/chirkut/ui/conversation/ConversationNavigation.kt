package app.chirkut.ui.conversation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.sample.SampleData

private const val CHAT_ID = "chatId"
private const val DISAPPEAR_AFTER = "disappearAfter"

/** The route of one chat. The chat id is the chat's name until chats are stored. */
const val CONVERSATION_ROUTE = "conversation/{$CHAT_ID}"
const val DISAPPEARING_ROUTE = "disappearing_messages"

fun conversationRoute(chatId: String): String = "conversation/${Uri.encode(chatId)}"

fun NavGraphBuilder.conversationScreens(navController: NavHostController) {
    composable(CONVERSATION_ROUTE) { entry -> ConversationDestination(entry, navController) }
    composable(DISAPPEARING_ROUTE) { DisappearingDestination(navController) }
}

// The picker hands its choice back through the conversation's saved state.
@Composable
private fun ConversationDestination(entry: NavBackStackEntry, navController: NavHostController) {
    val chatId = requireNotNull(entry.arguments?.getString(CHAT_ID)) { "route has no chat id" }
    val chat = SampleData.chats.first { it.name == chatId }
    val saved by entry.savedStateHandle
        .getStateFlow(DISAPPEAR_AFTER, DisappearAfter.Week.name)
        .collectAsState()
    val actions = ChatBarActions(
        onBack = { navController.popBackStack() },
        onVideoCall = {},
        onCall = {},
        onDisappearing = { navController.navigate(DISAPPEARING_ROUTE) }
    )
    ConversationScreen(chat, DisappearAfter.valueOf(saved), actions)
}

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
