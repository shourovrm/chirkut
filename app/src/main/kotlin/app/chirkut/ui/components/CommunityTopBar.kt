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
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** The app bar of the three main tabs: the community that is shown, search and the menu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityTopBar(name: String, actions: CommunityTopBarActions) {
    val joined by rememberJoinedCommunities()
    val several = joined.count { it.chats != null } > 1
    var choosing by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            CommunityMenu(choosing, onClose = { choosing = false }, actions.onOpenCommunities)
            Row(
                modifier = Modifier.clickable {
                    if (several) choosing = true else actions.onOpenCommunities()
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
            ) {
                Avatar(name.take(1).uppercase(), 0, size = Sizes.communityAvatar)
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more),
                    contentDescription = stringResource(R.string.action_switch_community)
                )
            }
        },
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
