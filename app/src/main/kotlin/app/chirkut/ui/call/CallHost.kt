package app.chirkut.ui.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavHostController
import app.chirkut.call.CallCenter
import app.chirkut.call.CurrentCall

/**
 * The call center of the running app, provided by the main session. It is null when there
 * is no community session, and then the screens show their sample content.
 */
val LocalCallCenter = staticCompositionLocalOf<CallCenter?> { null }

/** The screen of the call the center holds: Incoming call while it rings, then the call. */
@Composable
fun CallHost(center: CallCenter, onFinished: () -> Unit) {
    val call by center.current.collectAsState()
    when (val shown = call) {
        null -> LaunchedEffect(Unit) { onFinished() }
        is CurrentCall.Ringing -> RingingScreen(center, shown)
        is CurrentCall.InCall -> LiveCallScreen(shown.party.toParty(), shown.engine) {}
    }
}

/** Opens [LIVE_CALL_ROUTE] whenever a call starts ringing or being made. */
@Composable
fun NavigateOnCall(navController: NavHostController, center: CallCenter) {
    val call by center.current.collectAsState()
    val hasCall = call != null
    LaunchedEffect(hasCall) {
        if (hasCall) navController.navigate(LIVE_CALL_ROUTE) { launchSingleTop = true }
    }
}

@Composable
private fun RingingScreen(center: CallCenter, ringing: CurrentCall.Ringing) {
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.microphone) center.answer(cameraAllowed = granted.camera)
    }
    val actions = IncomingActions(
        onDecline = center::decline,
        onAnswer = { askPermissions(ringing.video) }
    )
    IncomingCallScreen(ringing.party.toParty(), ringing.video, actions)
}
