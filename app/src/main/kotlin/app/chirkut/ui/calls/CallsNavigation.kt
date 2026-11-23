package app.chirkut.ui.calls

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.ui.conversation.conversationRoute

private const val MEMBER_KEY = "memberKey"

const val ROUTE_NEW_CALL = "new_call"
const val ROUTE_CALL_INFO = "call_info/{$MEMBER_KEY}"

/** The call info of the person with this member key, as hex. */
fun callInfoRoute(memberKey: String) = "call_info/$memberKey"

/** Adds the New call and Call info screens to the app's navigation graph. */
fun NavGraphBuilder.newCallScreen(navController: NavHostController) {
    composable(ROUTE_NEW_CALL) { NewCallScreen(onBack = { navController.popBackStack() }) }
    composable(
        ROUTE_CALL_INFO,
        arguments = listOf(navArgument(MEMBER_KEY) { type = NavType.StringType })
    ) { entry ->
        CallInfoScreen(
            memberKey = entry.arguments?.getString(MEMBER_KEY) ?: error("route has no $MEMBER_KEY"),
            onBack = { navController.popBackStack() },
            onOpenChat = { navController.navigate(conversationRoute(it)) }
        )
    }
}
