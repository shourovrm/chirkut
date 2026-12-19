package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.appearance.rememberUnlock
import app.chirkut.community.CommunityException
import app.chirkut.community.OwnedServer
import app.chirkut.community.OwnedServers
import app.chirkut.community.Problem
import app.chirkut.community.SetupLink
import app.chirkut.community.newSetupLink
import app.chirkut.community.serverOrigin
import kotlinx.coroutines.launch

@Composable
private fun rememberOwnedServers(): OwnedServers {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    return remember { OwnedServers(app.database.settings()) }
}

/**
 * Where should the new community live? With a home this phone owns, the screen lock is asked
 * and the home gives a setup link. Without one, goes straight to [onNewHome].
 */
@Composable
fun StartPlaceRoute(
    onBack: () -> Unit,
    onNewHome: () -> Unit,
    onReady: (SetupLink) -> Unit
) {
    val owned = rememberOwnedServers()
    var home by remember { mutableStateOf<OwnedServer?>(null) }
    LaunchedEffect(Unit) {
        val known = owned.current()
        if (known == null) onNewHome() else home = known
    }
    home?.let { PlaceChoice(it, onBack, onNewHome, onReady) }
}

@Composable
private fun PlaceChoice(
    home: OwnedServer,
    onBack: () -> Unit,
    onNewHome: () -> Unit,
    onReady: (SetupLink) -> Unit
) {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    val confirmLock = rememberUnlock {
        scope.launch {
            state = FormState(busy = true)
            var link: SetupLink? = null
            state = FormState(attempt { link = home.newSetupLink() })
            link?.let(onReady)
        }
    }
    StartPlaceScreen(
        homeAddress = home.origin.removePrefix("https://"),
        onBack = onBack,
        onMyHome = confirmLock,
        onNewHome = onNewHome,
        state = state
    )
}

/** Takes the address and owner code of a home this phone did not set up, and checks them. */
@Composable
fun YourHomeRoute(onBack: () -> Unit, onReady: (SetupLink) -> Unit) {
    val owned = rememberOwnedServers()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    YourHomeScreen(
        onBack = onBack,
        onContinue = { address, ownerCode ->
            scope.launch {
                state = FormState(busy = true)
                var link: SetupLink? = null
                state = FormState(attempt { link = checkedLink(owned, address, ownerCode) })
                link?.let(onReady)
            }
        },
        state = state
    )
}

// The server has to accept the owner code before it is kept.
private suspend fun checkedLink(owned: OwnedServers, address: String, ownerCode: String): SetupLink {
    val origin = serverOrigin(address) ?: throw CommunityException(Problem.BadLink)
    val server = OwnedServer(origin, ownerCode)
    val link = server.newSetupLink()
    owned.remember(server)
    return link
}
