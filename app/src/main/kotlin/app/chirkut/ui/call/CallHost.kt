package app.chirkut.ui.call

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.util.Consumer
import androidx.navigation.NavHostController
import app.chirkut.ChirkutApplication
import app.chirkut.call.CallCenter
import app.chirkut.call.CallPerson
import app.chirkut.call.CurrentCall
import app.chirkut.call.answersCall

/** The call center of the running app, provided by the main session. */
val LocalCallCenter = staticCompositionLocalOf<CallCenter?> { null }

/** The person themselves as a call screen shows them, or null until their profile is read. */
@Composable
fun rememberOwnParty(): CallParty? {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    val center = LocalCallCenter.current
    val own by produceState<CallPerson?>(initialValue = null) {
        val profile = profiles.get() ?: return@produceState
        val key = center?.services?.ownKey() ?: ByteArray(0)
        value = CallPerson(key, profile.name)
    }
    return own?.toParty()
}

/** A call that connected and has ended: who it was with and how long it ran. */
class FinishedCall(val partyName: String, val seconds: Long)

/**
 * The ways out of the call screen. [onLeave] goes back to the chats while the call goes on.
 * When the call is over, [onFinished] gets it, or null when it never connected.
 */
class CallExits(
    val onLeave: () -> Unit,
    val onFinished: (FinishedCall?) -> Unit,
    val onOpenChat: (chatId: String) -> Unit
)

/**
 * The screen of the call the center holds: Incoming call while it rings, then the call, and
 * after a call nobody took, why.
 */
@Composable
fun CallHost(center: CallCenter, exits: CallExits) {
    val call by center.current.collectAsState()
    var lastInCall by remember { mutableStateOf<CurrentCall.InCall?>(null) }
    when (val shown = call) {
        null -> AfterCall(center, exits, lastInCall?.finished())
        is CurrentCall.Ringing -> RingingScreen(center, shown)
        is CurrentCall.InCall -> {
            SideEffect { lastInCall = shown }
            val leave = unlockFirst(exits.onLeave)
            BackHandler(onBack = leave)
            LiveCallScreen(shown, leave)
        }
    }
}

@Composable
private fun AfterCall(center: CallCenter, exits: CallExits, finished: FinishedCall?) {
    val untaken by center.untaken.collectAsState()
    when (val shown = untaken) {
        null -> LaunchedEffect(Unit) { exits.onFinished(finished) }
        else -> UntakenCallScreen(center, shown, exits.onOpenChat)
    }
}

// Answer on the call notification opens the app with an intent for that call. The call is answered
// here, where the microphone and camera can be asked for. The intent is used up once read.
@Composable
private fun AnswerFromNotification(callId: String, onAnswer: () -> Unit) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, callId) {
        if (answersCall(activity.intent, callId)) {
            activity.intent = Intent()
            onAnswer()
        }
        val listener = Consumer<Intent> { intent ->
            if (answersCall(intent, callId)) onAnswer()
        }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
}

// The time runs from the moment the phones connect, so a call without any never started.
private fun CurrentCall.InCall.finished(): FinishedCall? {
    val seconds = engine.state.value.elapsedSeconds
    return if (seconds == 0L) null else FinishedCall(party.name, seconds)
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
    // A video call can be answered with the camera off; the notification always answers with it on.
    val cameraOn = rememberSaveable { mutableStateOf(true) }
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.microphone) center.answer(cameraAllowed = granted.camera && cameraOn.value)
    }
    val camera = IncomingCamera(cameraOn.value) { cameraOn.value = it }
    val actions = IncomingActions(
        onDecline = { center.decline() },
        onAnswer = { askPermissions(ringing.video && cameraOn.value) },
        camera = camera.takeIf { ringing.video },
        onReply = { reply -> center.decline(reply) }
    )
    AnswerFromNotification(ringing.callId) { askPermissions(ringing.video) }
    // Back would leave the phone ringing on a screen without Answer and Decline.
    BackHandler {}
    val line = incomingLine(ringing.video, ringing.others)
    IncomingCallScreen(ringing.party.toParty(), line, actions)
}
