package app.chirkut.ui.settings

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.ui.Tab

const val SETTINGS_ROUTE = "settings"
const val PERMISSIONS_ROUTE = "settings/permissions"
const val COMMUNITIES_ROUTE = "settings/communities"
const val COMMUNITY_ROUTE = "settings/community"
internal const val CHATS_ROUTE = "settings/chats"
internal const val DISAPPEARING_ROUTE = "settings/chats/disappearing"
internal const val CALLS_ROUTE = "settings/calls"
internal const val NOTIFICATIONS_ROUTE = "settings/notifications"
internal const val PRIVACY_ROUTE = "settings/privacy"
internal const val APPEARANCE_ROUTE = "settings/appearance"
internal const val COMMUNITY_SKIN_ROUTE = "settings/community/skin"
internal const val HOME_ROUTE = "settings/community/home"
internal const val BACKUP_HOME_ROUTE = "settings/community/home/backup"
internal const val UPDATE_HOME_ROUTE = "settings/community/home/update"
internal const val ABOUT_ROUTE = "settings/about"
internal const val LICENCES_ROUTE = "settings/about/licences"
internal const val TEST_REPORTS_ROUTE = "settings/test-reports"

/** What a settings screen needs to move: open a route, go back, or return to the tabs. */
data class SettingsNav(val open: (String) -> Unit, val back: () -> Unit, val toTabs: () -> Unit)

/** Adds every settings screen to the app's navigation graph. */
fun NavGraphBuilder.settingsScreens(navController: NavHostController) {
    val nav = SettingsNav(
        open = { route -> navController.navigate(route) },
        back = { navController.popBackStack() },
        toTabs = { navController.popBackStack(Tab.Chats.route, inclusive = false) }
    )
    composable(SETTINGS_ROUTE) { SettingsHomeScreen(nav) }
    composable(NOTIFICATIONS_ROUTE) { WithSettings { NotificationsScreen(it, nav) } }
    composable(CALLS_ROUTE) { WithSettings { CallsSettingsScreen(it, nav) } }
    composable(CHATS_ROUTE) { WithSettings { ChatsSettingsScreen(it, nav) } }
    composable(DISAPPEARING_ROUTE) { WithSettings { DisappearingScreen(it, nav) } }
    composable(PRIVACY_ROUTE) { WithSettings { PrivacyScreen(it, nav) } }
    composable(APPEARANCE_ROUTE) { WithSettings { AppearanceScreen(it, nav) } }
    composable(PERMISSIONS_ROUTE) { WithSettings { PermissionsScreen(it, nav) } }
    composable(ABOUT_ROUTE) { AboutScreen(nav) }
    composable(LICENCES_ROUTE) { LicencesScreen(nav) }
    composable(TEST_REPORTS_ROUTE) { WithSettings { TestReportsScreen(it, nav) } }
    communityScreens(nav)
}

private fun NavGraphBuilder.communityScreens(nav: SettingsNav) {
    composable(COMMUNITIES_ROUTE) { CommunitiesScreen(nav) }
    composable(COMMUNITY_ROUTE) { CommunityScreen(nav) }
    composable(COMMUNITY_SKIN_ROUTE) { CommunitySkinScreen(nav) }
    composable(HOME_ROUTE) { HomeScreen(nav) }
    composable(BACKUP_HOME_ROUTE) { BackupHomeScreen(nav) }
    composable(UPDATE_HOME_ROUTE) { UpdateHomeScreen(nav) }
}
