package app.chirkut.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.ui.chats.Person
import app.chirkut.ui.chats.rememberStarter
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.goBack

const val SHARE_ROUTE = "share"

/** Where a shared item goes: a chat, or a person, whose chat is started when none exists. */
class ShareActions(
    val onBack: () -> Unit,
    val onChat: (chatId: String) -> Unit,
    val onPerson: (Person) -> Unit
)

/** Adds Share to to the app's navigation graph. Back drops the shared item. */
fun NavGraphBuilder.shareScreen(navController: NavHostController) {
    composable(SHARE_ROUTE) {
        val starter = rememberStarter(navController)
        ShareScreen(
            ShareActions(
                onBack = {
                    PendingShare.item = null
                    navController.goBack()
                },
                onChat = { chatId ->
                    navController.navigate(conversationRoute(chatId)) {
                        popUpTo(SHARE_ROUTE) { inclusive = true }
                    }
                },
                onPerson = starter::openPerson
            )
        )
    }
}

/** Opens Share to whenever another app shares something into Chirkut. */
@Composable
fun OpenShareWhenShared(navController: NavHostController) {
    val shared = PendingShare.item
    LaunchedEffect(shared) {
        if (shared != null) navController.navigate(SHARE_ROUTE) { launchSingleTop = true }
    }
}
