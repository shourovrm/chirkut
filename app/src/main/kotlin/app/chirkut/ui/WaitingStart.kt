package app.chirkut.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import app.chirkut.ChirkutApplication
import app.chirkut.community.Standing
import app.chirkut.ui.start.rememberCommunity

// A person without a profile starts at the welcome screen. One who joined a community and
// waits for an admin starts at the waiting screen. Everyone else starts on the Chats tab.
internal suspend fun startRouteOf(app: ChirkutApplication): String {
    if (app.database.ownProfile().get() == null) return WELCOME
    app.communities.resume()
    val shown = app.communities.shown.value.community.value
    val waiting = shown?.standingOf() == Standing.Waiting
    return if (waiting) NO_COMMUNITY else Tab.Chats.route
}

// Joining the first community leaves the person waiting, so the app moves to the waiting screen
// then. A second one is waited for in the list of communities.
@Composable
internal fun ShowWaitingHome(navController: NavHostController) {
    val community by rememberCommunity()
    val waiting = community?.standingOf() == Standing.Waiting
    LaunchedEffect(waiting) {
        if (waiting && navController.currentDestination?.route != NO_COMMUNITY) {
            navController.navigate(NO_COMMUNITY) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
}
