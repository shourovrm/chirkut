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
import app.chirkut.ui.goBack
import app.chirkut.ui.people.ROUTE_GUEST_LINK
import app.chirkut.ui.people.ROUTE_SCAN_CODE
import app.chirkut.ui.people.personRoute

const val NEW_CHAT_ROUTE = "new_chat"
const val NEW_GROUP_ROUTE = "new_group"
const val SEARCH_ROUTE = "search"

fun NavGraphBuilder.chatsScreens(navController: NavHostController) {
    composable(NEW_CHAT_ROUTE) {
        val starter = rememberStarter(navController)
        NewChatScreen(
            people = rememberEveryone(ChatServices.current),
            actions = NewChatActions(
                onBack = { navController.goBack() },
                onOpen = starter::openPerson,
                onOpenNotes = starter::openSelf,
                ways = OtherWays(
                    onNewGroup = { navController.navigate(NEW_GROUP_ROUTE) },
                    onScan = { navController.navigate(ROUTE_SCAN_CODE) },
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
                onBack = { navController.goBack() },
                onCreate = starter::createGroup
            )
        )
    }
    composable(SEARCH_ROUTE) {
        SearchScreen(
            onBack = { navController.goBack() },
            onOpenChat = { navController.navigate(conversationRoute(it)) },
            onOpenPerson = { navController.navigate(personRoute(it)) }
        )
    }
}

@Composable
internal fun rememberStarter(navController: NavHostController): ChatStarter {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember { ChatStarter(navController, ChatServices.current, scope, context) }
}
