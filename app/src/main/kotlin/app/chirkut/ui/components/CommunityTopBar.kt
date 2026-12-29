package app.chirkut.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.start.rememberTabCommunities
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** The app bar of the three main tabs: the community they list, or All, search and settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityTopBar(actions: CommunityTopBarActions) {
    TopAppBar(
        title = { CommunitySwitcher(actions.onOpenCommunities) },
        actions = {
            IconButton(onClick = actions.onOpenSearch) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = stringResource(R.string.action_search)
                )
            }
            IconButton(onClick = actions.onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.action_settings)
                )
            }
        }
    )
}

// With one community there is nothing to choose, so a tap opens the list of communities.
@Composable
private fun CommunitySwitcher(onOpenCommunities: () -> Unit) {
    val joined by rememberJoinedCommunities()
    val several = joined.count { it.chats != null } > 1
    val listed = rememberTabCommunities()
    val only = listed.singleOrNull()?.record
    var choosing by remember { mutableStateOf(false) }
    CommunityMenu(choosing, onClose = { choosing = false }, onOpenCommunities)
    Row(
        modifier = Modifier.clickable { if (several) choosing = true else onOpenCommunities() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        if (only != null) {
            CommunityAvatar(only, Sizes.communityAvatar)
        }
        Text(
            text = if (listed.size >
                1
            ) {
                stringResource(R.string.chats_all)
            } else {
                only?.name.orEmpty()
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            painter = painterResource(R.drawable.ic_expand_more),
            contentDescription = stringResource(R.string.action_switch_community)
        )
    }
}
