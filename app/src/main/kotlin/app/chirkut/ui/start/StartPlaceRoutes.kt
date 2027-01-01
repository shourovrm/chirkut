package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.ChirkutApplication
import app.chirkut.appearance.rememberUnlock
import app.chirkut.community.CommunityException
import app.chirkut.community.OwnedServer
import app.chirkut.community.OwnedServers
import app.chirkut.community.Problem
import app.chirkut.community.SetupLink
import app.chirkut.community.newSetupLink
import app.chirkut.community.serverOrigin
import app.chirkut.ui.goBack
import app.chirkut.ui.settings.BACKUP_HOME_ROUTE
import app.chirkut.ui.settings.MY_HOMES_ROUTE
import kotlinx.coroutines.launch

@Composable
fun rememberOwnedServers(): OwnedServers {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    return remember { OwnedServers(app.database.settings()) }
}

/** The homes this phone owns, or null while they are read. */
@Composable
fun rememberOwnedHomes(): State<List<OwnedServer>?> {
    val owned = rememberOwnedServers()
    return produceState<List<OwnedServer>?>(initialValue = null) { value = owned.all() }
}

/**
 * Where should the new community live? For a home this phone owns, the screen lock is asked
 * and the home gives a setup link. Without one, goes straight to [onNewHome].
 */
@Composable
fun StartPlaceRoute(onBack: () -> Unit, onNewHome: () -> Unit, onReady: (SetupLink) -> Unit) {
    val owned = rememberOwnedServers()
    val scope = rememberCoroutineScope()
    var homes by remember { mutableStateOf(emptyList<OwnedServer>()) }
    var picked by remember { mutableStateOf<OwnedServer?>(null) }
    var state by remember { mutableStateOf(FormState()) }
    LaunchedEffect(Unit) {
        homes = owned.all()
        if (homes.isEmpty()) onNewHome()
    }
    val confirmLock = rememberUnlock {
        val chosen = picked ?: return@rememberUnlock
        scope.launch {
            state = FormState(busy = true)
            var link: SetupLink? = null
            state = FormState(attempt { link = chosen.newSetupLink() })
            link?.let(onReady)
        }
    }
    if (homes.isEmpty()) return
    val actions = PlaceActions(
        onBack = onBack,
        onMyHome = {
            picked = it
            confirmLock()
        },
        onNewHome = onNewHome
    )
    StartPlaceScreen(homes, actions, state)
}

/** Takes the address and owner code of a home this phone did not set up, and checks them. */
@Composable
fun YourHomeRoute(onBack: () -> Unit, onScan: (() -> Unit)?, onReady: (SetupLink) -> Unit) {
    val owned = rememberOwnedServers()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    val actions = YourHomeActions(
        onBack = onBack,
        onScan = onScan,
        onContinue = { address, ownerCode ->
            scope.launch {
                state = FormState(busy = true)
                var link: SetupLink? = null
                state = FormState(attempt { link = checkedLink(owned, address, ownerCode) })
                link?.let(onReady)
            }
        }
    )
    YourHomeScreen(actions, state)
}

// The server has to accept the owner code before it is kept.
private suspend fun checkedLink(
    owned: OwnedServers,
    address: String,
    ownerCode: String
): SetupLink {
    val origin = serverOrigin(address) ?: throw CommunityException(Problem.BadLink)
    val server = OwnedServer(origin, ownerCode)
    val link = server.newSetupLink()
    owned.remember(server)
    return link
}

// Where a community starts when this phone may know a home of its own.
internal fun NavGraphBuilder.placeScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.goBack() }
    composable(START_PLACE) {
        StartPlaceRoute(
            onBack = back,
            onNewHome = {
                navController.navigate(START_GUIDE) { popUpTo(START_PLACE) { inclusive = true } }
            },
            onReady = { setup -> navController.openName(setup, START_PLACE) }
        )
    }
    composable(YOUR_HOME) {
        YourHomeRoute(
            onBack = back,
            onScan = { navController.navigate(JOIN_SCAN) },
            onReady = { setup -> navController.openName(setup, YOUR_HOME) }
        )
    }
    composable(ADD_YOUR_HOME) {
        YourHomeRoute(
            onBack = back,
            onScan = null,
            onReady = { setup -> navController.homeReady(setup, ADD_YOUR_HOME) }
        )
    }
}

// A home set up from Backup copy or from My homes ends back there. Set up from anywhere else,
// it goes on to name its community.
internal fun NavHostController.homeReady(setup: SetupLink, leaving: String) {
    val returned = popBackStack(BACKUP_HOME_ROUTE, inclusive = false) ||
        popBackStack(MY_HOMES_ROUTE, inclusive = false)
    if (!returned) openName(setup, leaving)
}

internal fun NavHostController.openName(setup: SetupLink, leaving: String) {
    navigate(nameCommunityRoute(setup)) { popUpTo(leaving) { inclusive = true } }
}
