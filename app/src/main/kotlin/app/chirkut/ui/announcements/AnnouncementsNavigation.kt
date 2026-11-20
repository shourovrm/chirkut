package app.chirkut.ui.announcements

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable

const val ANNOUNCEMENTS_ROUTE = "announcements"
const val NEW_NOTICE_ROUTE = "announcements/new"

/** [isAdmin] decides whether the reader gets the New notice button. */
fun NavGraphBuilder.announcementsScreens(
    navController: NavHostController,
    isAdmin: Boolean = false
) {
    composable(ANNOUNCEMENTS_ROUTE) {
        AnnouncementsScreen(
            isAdmin = isAdmin,
            onBack = { navController.popBackStack() },
            onNewNotice = { navController.navigate(NEW_NOTICE_ROUTE) }
        )
    }
    composable(NEW_NOTICE_ROUTE) {
        NewNoticeScreen(
            onClose = { navController.popBackStack() },
            onPost = {
                NoticeBoard.post(it)
                navController.popBackStack()
            }
        )
    }
}
