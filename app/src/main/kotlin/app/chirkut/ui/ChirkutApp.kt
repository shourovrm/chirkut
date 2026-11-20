package app.chirkut.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.ui.calls.CallsScreen
import app.chirkut.ui.chats.ChatsScreen
import app.chirkut.ui.components.CommunityTopBar
import app.chirkut.ui.people.PeopleScreen
import app.chirkut.ui.profile.OwnProfileScreen
import kotlinx.coroutines.launch

private const val WELCOME = "welcome"
private const val OWN_PROFILE = "own_profile"

private enum class Tab(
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

@Composable
fun ChirkutApp() {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    // Reading the saved profile opens the database, so it runs off the main thread and
    // the splash background stays up until the answer is known.
    val start by produceState<String?>(initialValue = null) {
        value = if (profiles.get() == null) WELCOME else Tab.Chats.route
    }
    val startRoute = start ?: return
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    NavHost(navController, startDestination = startRoute) {
        composable(WELCOME) {
            WelcomeScreen(onJoin = { navController.navigate(OWN_PROFILE) })
        }
        composable(OWN_PROFILE) {
            OwnProfileScreen(
                onBack = { navController.popBackStack() },
                onContinue = { profile ->
                    scope.launch {
                        profiles.save(profile)
                        navController.leaveWelcome()
                    }
                }
            )
        }
        for (tab in Tab.entries) {
            composable(tab.route) {
                TabScreen(tab, onSelect = { selected -> navController.switchTo(selected) })
            }
        }
    }
}

private fun NavHostController.leaveWelcome() {
    navigate(Tab.Chats.route) {
        popUpTo(WELCOME) { inclusive = true }
    }
}

// Back from Calls or People returns to Chats, and each tab keeps its scroll position.
private fun NavHostController.switchTo(tab: Tab) {
    navigate(tab.route) {
        popUpTo(Tab.Chats.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabScreen(tab: Tab, onSelect: (Tab) -> Unit) {
    Scaffold(
        topBar = { CommunityTopBar() },
        bottomBar = { TabBar(selected = tab, onSelect = onSelect) },
        floatingActionButton = { TabAction(tab) }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.Chats -> ChatsScreen(modifier)
            Tab.Calls -> CallsScreen(modifier)
            Tab.People -> PeopleScreen(modifier)
        }
    }
}

@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar {
        for (tab in Tab.entries) {
            val isSelected = tab == selected
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        painter = painterResource(if (isSelected) tab.selectedIcon else tab.icon),
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(tab.label)) }
            )
        }
    }
}

// The one primary action of each tab.
@Composable
private fun TabAction(tab: Tab) {
    val icon = when (tab) {
        Tab.Chats -> R.drawable.ic_edit_square
        Tab.Calls -> R.drawable.ic_add_call
        Tab.People -> R.drawable.ic_person_add
    }
    val label = when (tab) {
        Tab.Chats -> R.string.action_new_chat
        Tab.Calls -> R.string.action_new_call
        Tab.People -> R.string.action_invite
    }
    FloatingActionButton(
        onClick = {},
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label)
        )
    }
}
