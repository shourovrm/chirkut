package app.chirkut.ui.start

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.qr.QrScannerScreen
import app.chirkut.ui.call.CallActions
import app.chirkut.ui.call.CallRatingScreen
import app.chirkut.ui.call.CallSample
import app.chirkut.ui.call.CallScreen
import app.chirkut.ui.call.IncomingActions
import app.chirkut.ui.call.IncomingCallScreen
import app.chirkut.ui.call.VideoCallScreen
import app.chirkut.ui.calls.newCallScreen

const val JOIN_GUIDE = "join_guide"
const val JOIN_LINK = "join_link"
const val JOIN_SCAN = "join_scan"
const val START_GUIDE = "start_guide"
const val NAME_COMMUNITY = "name_community"
const val HOW_IT_WORKS = "how_it_works"

private const val MEMBER_ID = "memberId"
private const val LINK = "link"
private const val JOIN_LINK_PATTERN = "$JOIN_LINK?$LINK={$LINK}"
const val CALL = "call/{$MEMBER_ID}"
const val INCOMING_CALL = "incoming_call/{$MEMBER_ID}"
const val VIDEO_CALL = "video_call/{$MEMBER_ID}"
const val CALL_RATING = "call_rating/{$MEMBER_ID}"

// Where Begin leads: the page that opens a free Cloudflare account.
private const val START_ADDRESS = "https://dash.cloudflare.com/sign-up"

// Opens the Invite link screen with the field already filled.
fun joinLinkRoute(link: String) = "$JOIN_LINK?$LINK=${Uri.encode(link)}"

fun callRoute(memberId: Int) = "call/$memberId"

fun incomingCallRoute(memberId: Int) = "incoming_call/$memberId"

fun videoCallRoute(memberId: Int) = "video_call/$memberId"

fun callRatingRoute(memberId: Int) = "call_rating/$memberId"

/** Adds the starting screens and the call screens to the app's navigation graph. */
fun NavGraphBuilder.startAndCallScreens(navController: NavHostController) {
    startScreens(navController)
    callScreens(navController)
}

private fun NavGraphBuilder.startScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(JOIN_GUIDE) {
        JoinGuideScreen(
            onBack = back,
            onScan = { navController.navigate(JOIN_SCAN) },
            onPasteLink = { navController.navigate(JOIN_LINK) }
        )
    }
    composable(JOIN_SCAN) {
        QrScannerScreen(
            onResult = { link ->
                navController.navigate(joinLinkRoute(link)) {
                    popUpTo(JOIN_SCAN) { inclusive = true }
                }
            },
            onBack = back
        )
    }
    composable(JOIN_LINK_PATTERN, listOf(navArgument(LINK) { defaultValue = "" })) { entry ->
        val link = entry.arguments?.getString(LINK).orEmpty()
        JoinLinkScreen(onBack = back, onJoin = {}, initialLink = link)
    }
    composable(START_GUIDE) { StartGuideScreen(START_ADDRESS, onBack = back) }
    composable(NAME_COMMUNITY) {
        NameCommunityScreen(onBack = back, onCreate = {})
    }
    composable(HOW_IT_WORKS) { HowItWorksScreen(onBack = back) }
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
