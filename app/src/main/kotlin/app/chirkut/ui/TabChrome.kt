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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.community.isMember
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.calls.ROUTE_NEW_CALL
import app.chirkut.ui.chats.NEW_CHAT_ROUTE
import app.chirkut.ui.components.CommunityPicker
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.people.mayInvite
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.start.rememberTabCommunities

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
    val route: String,
    // What the list of communities is headed with.
    @StringRes val question: Int = label
)

private fun Tab.primaryAction() = when (this) {
    Tab.Chats -> PrimaryAction(R.drawable.ic_edit_square, R.string.action_new_chat, NEW_CHAT_ROUTE)
    Tab.Calls -> PrimaryAction(R.drawable.ic_add_call, R.string.action_new_call, ROUTE_NEW_CALL)
    Tab.People -> PrimaryAction(
        R.drawable.ic_person_add,
        R.string.action_invite,
        ROUTE_INVITE,
        question = R.string.chats_invite_to
    )
}

// Only an admin invites, and a guest has nobody else to write to or call. In a deleted
// community nothing can be started.
private fun Tab.isOpenTo(community: CommunityRecord): Boolean = when {
    community.home.gone -> false
    this == Tab.People -> community.mayInvite()
    else -> community.standingOf().isMember()
}

// The one primary action of each tab. It is for one community, so when it is possible in
// several, the person says which first. Inviting asks among all joined communities, also when the
// tab shows only one, so that nobody sends a link to the wrong one.
@Composable
internal fun TabAction(tab: Tab, navController: NavHostController) {
    val action = tab.primaryAction()
    val communities = rememberCommunities()
    val listed = rememberTabCommunities()
    val joined by rememberJoinedCommunities()
    val asked = if (tab == Tab.People) joined.filter { it.chats != null } else listed
    val possible = asked.filter { tab.isOpenTo(it.record) }
    // None while the communities are still being loaded, or when all of them were deleted.
    val first = possible.firstOrNull() ?: listed.find { !it.record.home.gone } ?: return
    var picking by remember { mutableStateOf(false) }
    val open: (JoinedCommunity) -> Unit = { community ->
        communities.show(community.service)
        navController.navigate(action.route)
    }
    ActionFab(action) {
        // Where it is possible in none, its screen says why.
        if (possible.size > 1) {
            picking = true
        } else {
            open(first)
        }
    }
    if (picking) {
        CommunityPicker(action.question, possible) { picked ->
            picking = false
            picked?.let(open)
        }
    }
}

@Composable
private fun ActionFab(action: PrimaryAction, onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(
            painter = painterResource(action.icon),
            contentDescription = stringResource(action.label)
        )
    }
}
