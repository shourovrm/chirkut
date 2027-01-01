package app.chirkut.ui.announcements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.isSelfAdmin
import app.chirkut.ui.goBack

const val ANNOUNCEMENTS_ROUTE = "announcements"
const val NEW_NOTICE_ROUTE = "announcements/new"

/** [isAdmin] decides whether the reader gets the New notice button. */
fun NavGraphBuilder.announcementsScreens(
    navController: NavHostController,
    isAdmin: Boolean = false
) {
    composable(ANNOUNCEMENTS_ROUTE) {
        AnnouncementsScreen(
            isAdmin = rememberIsAdmin(isAdmin),
            onBack = { navController.goBack() },
            onNewNotice = { navController.navigate(NEW_NOTICE_ROUTE) }
        )
    }
    composable(NEW_NOTICE_ROUTE) {
        val actions = rememberNoticeActions(ChatServices.current)
        NewNoticeScreen(
            onClose = { navController.goBack() },
            onPost = { notice, photos ->
                actions.post(notice, photos) { navController.popBackStack() }
            },
            posting = actions.posting
        )
    }
}

// With a ChatService the reader is an admin when the member list says so; without one the
// caller's flag stands, so the sample screens stay as they were.
@Composable
private fun rememberIsAdmin(sampleIsAdmin: Boolean): Boolean {
    val service = remember { ChatServices.current }
    val admin = produceState(sampleIsAdmin, service) {
        if (service != null) value = service.isSelfAdmin()
    }
    return admin.value
}
