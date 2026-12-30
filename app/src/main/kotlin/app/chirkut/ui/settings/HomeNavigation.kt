package app.chirkut.ui.settings

import android.net.Uri
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable

internal const val MY_HOMES_ROUTE = "settings/homes"

private const val HOME_ARGUMENT = "home"
private const val HOME_PAGE_PATTERN = "$MY_HOMES_ROUTE/{$HOME_ARGUMENT}"
private const val UPDATE_PATTERN = "$HOME_PAGE_PATTERN/update"
private const val REMOVE_PATTERN = "$HOME_PAGE_PATTERN/remove"

/** The page of the home at [origin]. */
internal fun homePageRoute(origin: String) = "$MY_HOMES_ROUTE/${Uri.encode(origin)}"

internal fun updateHomeRoute(origin: String) = "${homePageRoute(origin)}/update"

internal fun removeHomeRoute(origin: String) = "${homePageRoute(origin)}/remove"

private fun NavBackStackEntry.homeOrigin(): String =
    requireNotNull(arguments?.getString(HOME_ARGUMENT)) { "route has no $HOME_ARGUMENT" }

/** Adds My homes and the screens of one home to the app's navigation graph. */
internal fun NavGraphBuilder.homeScreens(navController: NavHostController, nav: SettingsNav) {
    composable(MY_HOMES_ROUTE) { MyHomesScreen(nav) }
    composable(HOME_PAGE_PATTERN) { HomePageScreen(it.homeOrigin(), nav) }
    composable(UPDATE_PATTERN) { UpdateHomeScreen(it.homeOrigin(), nav.back) }
    composable(REMOVE_PATTERN) {
        RemoveHomeScreen(
            origin = it.homeOrigin(),
            onBack = nav.back,
            onRemoved = { navController.popBackStack(MY_HOMES_ROUTE, inclusive = false) }
        )
    }
}
