package app.chirkut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.conversation.colorIndexOf
import app.chirkut.ui.theme.Sizes

/** The initial of a community on its own colour. */
@Composable
fun CommunityAvatar(community: CommunityRecord, size: Dp = Sizes.avatar) {
    Avatar(community.name.take(1).uppercase(), colorIndexOf(community.id), size)
}
