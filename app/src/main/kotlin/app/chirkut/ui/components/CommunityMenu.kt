package app.chirkut.ui.components

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities

/**
 * Chooses what the tabs list: all communities, or one. Its last line leads to the list of
 * communities.
 */
@Composable
fun CommunityMenu(expanded: Boolean, onClose: () -> Unit, onOpenCommunities: () -> Unit) {
    val communities = rememberCommunities()
    val joined by rememberJoinedCommunities()
    DropdownMenu(expanded = expanded, onDismissRequest = onClose) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.chats_all)) },
            onClick = {
                communities.choice.choose(null)
                onClose()
            }
        )
        for (community in joined.filter { it.chats != null }) {
            DropdownMenuItem(
                text = { Text(community.record.name) },
                onClick = {
                    communities.choice.choose(community.record.id)
                    onClose()
                }
            )
        }
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(R.string.settings_communities)) },
            onClick = {
                onClose()
                onOpenCommunities()
            }
        )
    }
}
