package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.people.ROUTE_GUEST_LINK
import app.chirkut.ui.people.ROUTE_MY_CODE
import app.chirkut.ui.people.memberRoute
import app.chirkut.ui.start.JOIN_SCAN

const val NEW_CHAT_ROUTE = "new_chat"
const val NEW_GROUP_ROUTE = "new_group"
const val SEARCH_ROUTE = "search"

fun NavGraphBuilder.chatsScreens(navController: NavHostController) {
    composable(NEW_CHAT_ROUTE) {
        val starter = rememberStarter(navController)
        NewChatScreen(
            people = rememberPeople(ChatServices.current) +
                rememberOutsiders(ChatServices.current),
            actions = NewChatActions(
                onBack = { navController.popBackStack() },
                onOpen = starter::openPerson,
                onNewGroup = { navController.navigate(NEW_GROUP_ROUTE) },
                onMessageYourself = starter::openSelf,
                codes = CodeActions(
                    onScan = { navController.navigate(JOIN_SCAN) },
                    onShowOwn = { navController.navigate(ROUTE_MY_CODE) },
                    onGuestLink = { navController.navigate(ROUTE_GUEST_LINK) }
                )
            )
        )
    }
    composable(NEW_GROUP_ROUTE) {
        val starter = rememberStarter(navController)
        NewGroupScreen(
            people = rememberPeople(ChatServices.current),
            actions = NewGroupActions(
                onBack = { navController.popBackStack() },
                onCreate = starter::createGroup
            )
        )
    }
    composable(SEARCH_ROUTE) {
        SearchScreen(
            onBack = { navController.popBackStack() },
            onOpenChat = { navController.navigate(conversationRoute(it)) },
            onOpenMember = { navController.navigate(memberRoute(it)) }
        )
    }
}

@Composable
internal fun rememberStarter(navController: NavHostController): ChatStarter {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember { ChatStarter(navController, ChatServices.current, scope, context) }
}
