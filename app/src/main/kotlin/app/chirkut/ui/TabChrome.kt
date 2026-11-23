package app.chirkut.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.ui.calls.ROUTE_NEW_CALL
import app.chirkut.ui.chats.NEW_CHAT_ROUTE
import app.chirkut.ui.people.ROUTE_INVITE

@Composable
internal fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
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

// The app bar of the tabs while the phone is in no community: the name and the menu only.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoCommunityTopBar(onOpenSettings: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.action_settings)
                )
            }
        }
    )
}

private data class PrimaryAction(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val route: String
)

// The one primary action of each tab.
@Composable
internal fun TabAction(tab: Tab, navController: NavHostController) {
    val action = when (tab) {
        Tab.Chats -> PrimaryAction(
            R.drawable.ic_edit_square,
            R.string.action_new_chat,
            NEW_CHAT_ROUTE
        )
        Tab.Calls -> PrimaryAction(R.drawable.ic_add_call, R.string.action_new_call, ROUTE_NEW_CALL)
        Tab.People -> PrimaryAction(R.drawable.ic_person_add, R.string.action_invite, ROUTE_INVITE)
    }
    FloatingActionButton(
        onClick = { navController.navigate(action.route) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(
            painter = painterResource(action.icon),
            contentDescription = stringResource(action.label)
        )
    }
}
