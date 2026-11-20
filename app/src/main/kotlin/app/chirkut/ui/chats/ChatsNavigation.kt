package app.chirkut.ui.chats

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.ui.conversation.conversationRoute

const val NEW_CHAT_ROUTE = "new_chat"
const val NEW_GROUP_ROUTE = "new_group"

fun NavGraphBuilder.chatsScreens(navController: NavHostController) {
    composable(NEW_CHAT_ROUTE) {
        NewChatScreen(
            onBack = { navController.popBackStack() },
            onOpenChat = { name -> navController.openChat(name) },
            onNewGroup = { navController.navigate(NEW_GROUP_ROUTE) }
        )
    }
    composable(NEW_GROUP_ROUTE) {
        NewGroupScreen(
            onBack = { navController.popBackStack() },
            onCreate = { name, members ->
                ChatList.addGroup(name, members)
                navController.openChat(name)
            }
        )
    }
}

// The new chat screens are left behind, so Back from the chat returns to the Chats tab.
private fun NavHostController.openChat(name: String) {
    navigate(conversationRoute(name)) {
        popUpTo(NEW_CHAT_ROUTE) { inclusive = true }
    }
}
