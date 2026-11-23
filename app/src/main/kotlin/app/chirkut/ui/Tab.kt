package app.chirkut.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import app.chirkut.R

internal enum class Tab(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
) {
    Chats(
        route = "chats",
        label = R.string.tab_chats,
        icon = R.drawable.ic_chat,
        selectedIcon = R.drawable.ic_chat_filled
    ),
    Calls(
        route = "calls",
        label = R.string.tab_calls,
        icon = R.drawable.ic_call,
        selectedIcon = R.drawable.ic_call_filled
    ),
    People(
        route = "people",
        label = R.string.tab_people,
        icon = R.drawable.ic_group,
        selectedIcon = R.drawable.ic_group_filled
    )
}

/** True when this screen is one of the tabs. */
internal fun NavBackStackEntry.isTab(): Boolean = Tab.entries.any { it.route == destination.route }

// Back from Calls or People returns to Chats, and each tab keeps its scroll position.
internal fun NavHostController.switchTo(tab: Tab) {
    navigate(tab.route) {
        popUpTo(Tab.Chats.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
