package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_CALLS_PAGE
import kotlinx.coroutines.launch

private val CallSteps = listOf(
    GuideStep(R.string.calls_step_activate),
    GuideStep(R.string.code_step_return)
)

/**
 * Offers to turn on Cloudflare's relay for calls, which only the person can activate. The home
 * works without it, so Later is always open. [turnOn] says whether it is on now.
 */
@Composable
fun TurnOnCallsScreen(
    turnOn: suspend () -> Boolean,
    onBack: () -> Unit,
    onDone: (on: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    var stillOff by remember { mutableStateOf(false) }
    val check: () -> Unit = {
        scope.launch {
            state = FormState(busy = true)
            var on = false
            state = FormState(attempt { on = turnOn() })
            stillOff = !on && state.problem == null
            if (on) onDone(true)
        }
    }
    StartScaffold(title = R.string.calls_ready_title, onBack = onBack) {
        Text(stringResource(R.string.calls_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.calls_text), style = MaterialTheme.typography.bodyLarge)
        NumberedSteps(CallSteps)
        state.problem?.let { ProblemLine(it) }
        if (stillOff) HomeNote(R.string.calls_still_off)
        Spacer(Modifier.weight(1f))
        CallButtons(busy = state.busy, onTurnedOn = check, onLater = { onDone(false) })
    }
}

@Composable
private fun CallButtons(busy: Boolean, onTurnedOn: () -> Unit, onLater: () -> Unit) {
    val openCallsPage = rememberOpenCallsPage()
    var opened by rememberSaveable { mutableStateOf(false) }
    val open = {
        openCallsPage()
        opened = true
    }
    if (opened) {
        StartButton(R.string.calls_turned_on, onClick = onTurnedOn, enabled = !busy)
        StartSecondButton(R.string.code_open_cloudflare, onClick = open)
    } else {
        StartButton(R.string.code_open_cloudflare, onClick = open)
    }
    TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.calls_later))
    }
}

/** Opens the page of Cloudflare where its relay for calls is activated. */
@Composable
fun rememberOpenCallsPage(): () -> Unit {
    val context = LocalContext.current
    return {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CLOUDFLARE_CALLS_PAGE)))
    }
}
