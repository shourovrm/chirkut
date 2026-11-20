package app.chirkut.ui.start

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import app.chirkut.ui.calls.newCallScreen

/** Adds the starting screens and the New call screen to the app's navigation graph. */
fun NavGraphBuilder.startAndCallScreens(navController: NavHostController) {
    startScreens(navController)
    newCallScreen(navController)
}
