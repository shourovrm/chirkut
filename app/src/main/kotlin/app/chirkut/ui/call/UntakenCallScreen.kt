package app.chirkut.ui.call

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.CallCenter
import app.chirkut.call.UntakenCall
import app.chirkut.storage.CallFailure
import app.chirkut.ui.theme.Spacing

/** Says why nobody took the call, and offers to write to the person or to call again. */
@Composable
fun UntakenCallScreen(
    center: CallCenter,
    untaken: UntakenCall,
    onOpenChat: (chatId: String) -> Unit
) {
    val close = { center.untaken.value = null }
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.microphone) {
            center.startCall(listOf(untaken.party.key), untaken.video && granted.camera)
        }
    }
    val openChat = unlockFirst {
        onOpenChat(untaken.chatId)
        close()
    }
    BackHandler(onBack = close)
    CallGround {
        Box(modifier = Modifier.weight(1f)) {
            CallIdentity(untaken.party.toParty(), stringResource(failureLabel(untaken.failure)))
            LeaveScreenButton(close)
        }
        UntakenCallControls(openChat, onCallAgain = { askPermissions(untaken.video) })
    }
}

@Composable
private fun UntakenCallControls(onMessage: () -> Unit, onCallAgain: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            val look = ControlLook(R.drawable.ic_chat, R.string.people_message)
            WideCallButton(look, quietCallColors(), onMessage)
        }
        Box(modifier = Modifier.weight(1f)) {
            val look = ControlLook(R.drawable.ic_call, R.string.call_again)
            WideCallButton(look, ButtonDefaults.buttonColors(), onCallAgain)
        }
    }
}

@StringRes
internal fun failureLabel(failure: CallFailure): Int = when (failure) {
    CallFailure.NoAnswer -> R.string.call_no_answer
    CallFailure.NotReached -> R.string.call_not_reached
}
