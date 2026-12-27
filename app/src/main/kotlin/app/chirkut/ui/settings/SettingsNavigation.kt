package app.chirkut.ui.settings

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable

const val SETTINGS_ROUTE = "settings"
const val CHATS_ROUTE = "settings/chats"
const val DISAPPEARING_ROUTE = "settings/chats/disappearing"
const val CALLS_ON_PHONE_ROUTE = "settings/calls-on-phone"
const val CALLS_ROUTE = "settings/calls"
const val NOTIFICATIONS_ROUTE = "settings/notifications"
const val PRIVACY_ROUTE = "settings/privacy"
const val APPEARANCE_ROUTE = "settings/appearance"
const val TEXT_SIZE_ROUTE = "settings/appearance/text-size"
const val LANGUAGE_ROUTE = "settings/appearance/language"
const val THEME_ROUTE = "settings/appearance/theme"
const val SKIN_ROUTE = "settings/appearance/skin"
const val COMMUNITIES_ROUTE = "settings/communities"
const val COMMUNITY_SKIN_ROUTE = "settings/community-skin"
const val BACKUP_HOME_ROUTE = "settings/backup-home"
const val UPDATE_HOME_ROUTE = "settings/update-home"
const val STORAGE_ROUTE = "settings/storage"
const val ABOUT_ROUTE = "settings/about"
const val TEST_REPORTS_ROUTE = "settings/test-reports"

private const val COMMUNITY_NAME = "name"
private const val COMMUNITY_PATTERN = "settings/community/{$COMMUNITY_NAME}"

/** The route of the settings of one community, by its name. */
fun communitySettingsRoute(communityName: String) =
    "settings/community/${Uri.encode(communityName)}"

/** What a settings screen needs to move: open a route, or go back. */
data class SettingsNav(val open: (String) -> Unit, val back: () -> Unit)

/** Adds every settings screen to the app's navigation graph. */
fun NavGraphBuilder.settingsScreens(
    navController: NavHostController,
    actions: SettingsActions = SettingsActions()
) {
    val nav = SettingsNav(
        open = { route -> navController.navigate(route) },
        back = { navController.popBackStack() }
    )
    composable(SETTINGS_ROUTE) { WithSettings { SettingsHomeScreen(it, nav, actions) } }
    chatsAndCallsScreens(nav, actions)
    privacyAndAppearanceScreens(nav, actions)
    communityScreens(nav, actions)
    phoneScreens(nav, actions)
}

private fun NavGraphBuilder.chatsAndCallsScreens(nav: SettingsNav, actions: SettingsActions) {
    composable(CHATS_ROUTE) { WithSettings { ChatsSettingsScreen(it, nav) } }
    composable(DISAPPEARING_ROUTE) { WithSettings { DisappearingScreen(it, nav) } }
    composable(CALLS_ON_PHONE_ROUTE) { WithSettings { CallsOnPhoneScreen(it, nav) } }
    composable(CALLS_ROUTE) { WithSettings { CallsSettingsScreen(it, nav, actions.phone) } }
    composable(NOTIFICATIONS_ROUTE) {
        WithSettings { NotificationsScreen(it, nav, actions.phone) }
    }
}

private fun NavGraphBuilder.privacyAndAppearanceScreens(
    nav: SettingsNav,
    actions: SettingsActions
) {
    composable(PRIVACY_ROUTE) { WithSettings { PrivacyScreen(it, nav, actions.people) } }
    composable(APPEARANCE_ROUTE) { WithSettings { AppearanceScreen(it, nav) } }
    composable(TEXT_SIZE_ROUTE) { WithSettings { TextSizeScreen(it, nav) } }
    composable(LANGUAGE_ROUTE) { WithSettings { LanguageScreen(it, nav) } }
    composable(THEME_ROUTE) { WithSettings { ThemeScreen(it, nav) } }
    composable(SKIN_ROUTE) { WithSettings { ChatSkinSettingsScreen(it, nav) } }
}

private fun NavGraphBuilder.communityScreens(nav: SettingsNav, actions: SettingsActions) {
    composable(COMMUNITIES_ROUTE) { CommunitiesScreen(nav, actions.communities) }
    composable(COMMUNITY_SKIN_ROUTE) { CommunitySkinScreen(nav) }
    composable(BACKUP_HOME_ROUTE) { BackupHomeScreen(nav) }
    composable(UPDATE_HOME_ROUTE) { UpdateHomeScreen(nav) }
    composable(COMMUNITY_PATTERN) { entry ->
        val name = entry.arguments?.getString(COMMUNITY_NAME).orEmpty()
        CommunitySettingsScreen(name, nav, actions.communities)
    }
}

private fun NavGraphBuilder.phoneScreens(nav: SettingsNav, actions: SettingsActions) {
    composable(STORAGE_ROUTE) { WithSettings { StorageScreen(it, nav) } }
    composable(ABOUT_ROUTE) { AboutScreen(nav, actions.about) }
    composable(TEST_REPORTS_ROUTE) {
        WithSettings { TestReportsScreen(it, nav, actions.reports) }
    }
}
