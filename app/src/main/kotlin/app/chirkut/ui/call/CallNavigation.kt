package app.chirkut.ui.call

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable

const val TEST_CALL_ROUTE = "settings/test-call"

/** Adds the call engine's own screens to the app's navigation graph. */
fun NavGraphBuilder.callEngineScreens(navController: NavHostController) {
    composable(TEST_CALL_ROUTE) { TestCallScreen(onBack = { navController.popBackStack() }) }
}
