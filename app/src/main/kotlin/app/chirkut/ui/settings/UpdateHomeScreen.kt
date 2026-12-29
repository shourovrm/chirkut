package app.chirkut.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.start.CloudflareCodeScreen
import app.chirkut.ui.start.FormState
import app.chirkut.ui.start.HomeNote
import app.chirkut.ui.start.ProblemLine
import app.chirkut.ui.start.StartButton
import app.chirkut.ui.start.StartScaffold
import app.chirkut.ui.start.attempt
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberHomeSetup
import app.chirkut.ui.start.rememberOpenCallsPage

/** Takes a code made at Cloudflare, then updates the home of the community with it. */
@Composable
fun UpdateHomeScreen(nav: SettingsNav) {
    val setup = rememberHomeSetup()
    val community by rememberCommunity()
    val origin = community?.address()?.origin ?: return
    // Not saveable: the code opens the person's Cloudflare account, so it stays out of saved state.
    var code by remember { mutableStateOf<String?>(null) }
    val pasted = code
    if (pasted == null) {
        CloudflareCodeScreen(pagesBefore = 0, onBack = nav.back, onCode = { code = it })
    } else {
        HomeUpdate(
            update = { setup.updateWithCode(origin, pasted) },
            onBack = { code = null },
            onDone = nav.back
        )
    }
}

@Composable
private fun HomeUpdate(update: suspend () -> Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    var state by remember { mutableStateOf(FormState(busy = true)) }
    var hasCallRelay by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { state = FormState(attempt { hasCallRelay = update() }) }
    StartScaffold(title = R.string.settings_update_home, onBack = onBack) {
        val failed = state.problem
        when {
            state.busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
            failed != null -> ProblemLine(failed)
            else -> {
                Text(
                    text = stringResource(R.string.settings_home_updated),
                    style = MaterialTheme.typography.bodyLarge
                )
                if (!hasCallRelay) NoCallRelay()
                HomeNote(R.string.home_delete_code)
                StartButton(label = R.string.settings_close, onClick = onDone)
            }
        }
    }
}

@Composable
private fun NoCallRelay() {
    HomeNote(R.string.home_no_call_relay)
    TextButton(onClick = rememberOpenCallsPage(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.code_open_cloudflare))
    }
}
