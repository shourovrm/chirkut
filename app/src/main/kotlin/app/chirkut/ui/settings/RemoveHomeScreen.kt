package app.chirkut.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.R
import app.chirkut.community.HomeCommunity
import app.chirkut.community.OwnedHome
import app.chirkut.ui.start.CloudflareCodeScreen
import app.chirkut.ui.start.FormState
import app.chirkut.ui.start.ProblemLine
import app.chirkut.ui.start.StartScaffold
import app.chirkut.ui.start.attempt
import app.chirkut.ui.start.rememberHomeSetup
import app.chirkut.ui.start.rememberOwnedHomes
import app.chirkut.ui.start.rememberOwnedServers

/** Takes a code made at Cloudflare, then removes the home at [origin] there and here. */
@Composable
fun RemoveHomeScreen(origin: String, onBack: () -> Unit, onRemoved: () -> Unit) {
    val homes by rememberOwnedHomes()
    val home = homes?.find { it.origin == origin } ?: return
    // Not saveable: the code opens the person's Cloudflare account, so it stays out of saved state.
    var code by remember { mutableStateOf<String?>(null) }
    val pasted = code
    if (pasted == null) {
        CloudflareCodeScreen(pagesBefore = 0, onBack = onBack, onCode = { code = it })
    } else {
        val setup = rememberHomeSetup()
        val owned = rememberOwnedServers()
        // A community may have appeared since the question, so the home is asked again.
        val remove = suspend {
            val left = OwnedHome(home).communities()
            if (left.isEmpty()) {
                setup.removeWithCode(origin, pasted)
                owned.forget(origin)
            }
            left
        }
        HomeRemoval(remove, onBack = { code = null }, onRemoved = onRemoved)
    }
}

/** Runs [remove], which gives back the communities that keep the home, none once it is gone. */
@Composable
private fun HomeRemoval(
    remove: suspend () -> List<HomeCommunity>,
    onBack: () -> Unit,
    onRemoved: () -> Unit
) {
    BackHandler(onBack = onBack)
    var state by remember { mutableStateOf(FormState(busy = true)) }
    var left by remember { mutableStateOf(emptyList<HomeCommunity>()) }
    LaunchedEffect(Unit) {
        state = FormState(attempt { left = remove() })
        if (state.problem == null && left.isEmpty()) onRemoved()
    }
    StartScaffold(title = R.string.home_remove, onBack = onBack) {
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.problem?.let { ProblemLine(it) }
    }
    if (left.isNotEmpty()) NotEmptyDialog(left, onBack)
}
