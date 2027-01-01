package app.chirkut.ui.call

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.call.CallCenter
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.goBack

const val TEST_CALL_ROUTE = "settings/test-call"
const val LIVE_CALL_ROUTE = "live_call"

/**
 * Adds the call engine's own screens to the app's navigation graph. With a [center] the
 * screen of its current call is added too.
 */
fun NavGraphBuilder.callEngineScreens(
    navController: NavHostController,
    center: CallCenter? = null
) {
    composable(TEST_CALL_ROUTE) { TestCallScreen(onBack = { navController.goBack() }) }
    if (center == null) return
    val close: () -> Unit = { navController.popBackStack(LIVE_CALL_ROUTE, inclusive = true) }
    composable(LIVE_CALL_ROUTE) {
        CallHost(
            center = center,
            exits = CallExits(
                onLeave = close,
                onFinished = close,
                onOpenChat = { chatId ->
                    navController.navigate(conversationRoute(chatId)) {
                        popUpTo(LIVE_CALL_ROUTE) { inclusive = true }
                    }
                }
            )
        )
    }
}
