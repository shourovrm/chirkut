package app.chirkut.ui.calls

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.ui.start.callRoute
import app.chirkut.ui.start.videoCallRoute

const val ROUTE_NEW_CALL = "new_call"

/** Adds the New call screen to the app's navigation graph. */
fun NavGraphBuilder.newCallScreen(navController: NavHostController) {
    composable(ROUTE_NEW_CALL) {
        NewCallScreen(
            onBack = { navController.popBackStack() },
            onCall = { memberId -> navController.navigate(callRoute(memberId)) },
            onVideo = { memberId -> navController.navigate(videoCallRoute(memberId)) }
        )
    }
}
