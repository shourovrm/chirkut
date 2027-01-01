package app.chirkut.ui.call

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.call.CallCenter
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.goBack

const val TEST_CALL_ROUTE = "settings/test-call"
const val LIVE_CALL_ROUTE = "live_call"

private const val PARTY_NAME = "name"
private const val SECONDS = "seconds"
private const val CALL_RATING = "call_rating/{$PARTY_NAME}/{$SECONDS}"

private fun callRatingRoute(finished: FinishedCall) =
    "call_rating/${Uri.encode(finished.partyName)}/${finished.seconds}"

/**
 * Adds the call engine's own screens to the app's navigation graph. With a [center] the
 * screen of its current call is added too, and the rating screen that follows a call.
 */
fun NavGraphBuilder.callEngineScreens(
    navController: NavHostController,
    center: CallCenter? = null
) {
    composable(TEST_CALL_ROUTE) { TestCallScreen(onBack = { navController.goBack() }) }
    if (center == null) return
    composable(LIVE_CALL_ROUTE) {
        CallHost(
            center = center,
            exits = CallExits(
                onLeave = { navController.popBackStack(LIVE_CALL_ROUTE, inclusive = true) },
                onFinished = { finished -> navController.leaveCall(finished) },
                onOpenChat = { chatId ->
                    navController.navigate(conversationRoute(chatId)) {
                        popUpTo(LIVE_CALL_ROUTE) { inclusive = true }
                    }
                }
            )
        )
    }
    val arguments = listOf(navArgument(SECONDS) { type = NavType.LongType })
    composable(CALL_RATING, arguments) { entry ->
        val name = entry.arguments?.getString(PARTY_NAME).orEmpty()
        val seconds = entry.arguments?.getLong(SECONDS) ?: 0L
        CallRatingScreen(name, formatElapsed(seconds), onDone = { navController.goBack() })
    }
}

// A call that connected is followed by the rating screen, in the call's place.
private fun NavHostController.leaveCall(finished: FinishedCall?) {
    if (finished == null) {
        popBackStack(LIVE_CALL_ROUTE, inclusive = true)
        return
    }
    navigate(callRatingRoute(finished)) { popUpTo(LIVE_CALL_ROUTE) { inclusive = true } }
}
