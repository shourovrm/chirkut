package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.ui.call.CallActions
import app.chirkut.ui.call.CallRatingScreen
import app.chirkut.ui.call.CallSample
import app.chirkut.ui.call.CallScreen
import app.chirkut.ui.call.IncomingActions
import app.chirkut.ui.call.IncomingCallScreen
import app.chirkut.ui.call.VideoCallScreen
import app.chirkut.ui.calls.newCallScreen

private const val MEMBER_ID = "memberId"
const val CALL = "call/{$MEMBER_ID}"
const val INCOMING_CALL = "incoming_call/{$MEMBER_ID}"
const val VIDEO_CALL = "video_call/{$MEMBER_ID}"
const val CALL_RATING = "call_rating/{$MEMBER_ID}"

fun callRoute(memberId: Int) = "call/$memberId"

fun incomingCallRoute(memberId: Int) = "incoming_call/$memberId"

fun videoCallRoute(memberId: Int) = "video_call/$memberId"

fun callRatingRoute(memberId: Int) = "call_rating/$memberId"

/** Adds the starting screens and the call screens to the app's navigation graph. */
fun NavGraphBuilder.startAndCallScreens(navController: NavHostController) {
    startScreens(navController)
    callScreens(navController)
}

private fun NavGraphBuilder.callScreens(navController: NavHostController) {
    newCallScreen(navController)
    val memberArgument = listOf(navArgument(MEMBER_ID) { type = NavType.IntType })
    composable(CALL, memberArgument) { entry ->
        val id = entry.memberId()
        val actions = CallActions(
            onEnd = { navController.endCall(id, leaving = CALL) },
            onVideo = { navController.navigate(videoCallRoute(id)) }
        )
        CallScreen(CallSample.partyOf(id), CallSample.status, actions)
    }
    composable(VIDEO_CALL, memberArgument) { entry ->
        val id = entry.memberId()
        val actions = CallActions(
            onEnd = { navController.endCall(id, leaving = VIDEO_CALL) },
            onVideo = { navController.switchTo(callRoute(id), leaving = VIDEO_CALL) }
        )
        VideoCallScreen(CallSample.partyOf(id), CallSample.status, actions)
    }
    composable(INCOMING_CALL, memberArgument) { entry ->
        IncomingCall(entry.memberId(), navController)
    }
    composable(CALL_RATING, memberArgument) { entry ->
        CallRatingScreen(
            party = CallSample.partyOf(entry.memberId()),
            elapsed = CallSample.ELAPSED,
            onDone = { navController.popBackStack() }
        )
    }
}

@Composable
private fun IncomingCall(memberId: Int, navController: NavHostController) {
    val answered = if (CallSample.INCOMING_IS_VIDEO) {
        videoCallRoute(memberId)
    } else {
        callRoute(memberId)
    }
    val actions = IncomingActions(
        onDecline = { navController.popBackStack() },
        onAnswer = { navController.switchTo(answered, leaving = INCOMING_CALL) }
    )
    IncomingCallScreen(CallSample.partyOf(memberId), CallSample.INCOMING_IS_VIDEO, actions)
}

private fun NavBackStackEntry.memberId() = requireNotNull(arguments).getInt(MEMBER_ID)

private fun NavHostController.endCall(memberId: Int, leaving: String) =
    switchTo(callRatingRoute(memberId), leaving)

// Replaces the screen with the route [leaving] by [route], so Back does not return to it.
private fun NavHostController.switchTo(route: String, leaving: String) {
    navigate(route) {
        popUpTo(leaving) { inclusive = true }
    }
}
