package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.HomeCommunity
import app.chirkut.community.JoinedCommunity
import app.chirkut.community.OwnedHome
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.LossButton
import app.chirkut.ui.components.OpensMark
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.dayAndMonth
import app.chirkut.ui.conversation.colorIndexOf
import app.chirkut.ui.start.rememberCommunities
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.start.rememberToasting

/** A community of a home. A tap opens its page, or asks about one this phone is not in. */
@Composable
internal fun HomeCommunityRow(page: HomePage, community: HomeCommunity) {
    val communities = rememberCommunities()
    val member = rememberMembership(page, community)
    var asking by rememberSaveable { mutableStateOf(false) }
    val open = {
        if (member == null) {
            asking = true
        } else {
            communities.show(member.service)
            page.nav.open(COMMUNITY_ROUTE)
        }
    }
    val detail = detailOf(community)
    ListItem(
        headlineContent = { RowName(community.name) },
        supportingContent = if (detail.isEmpty()) null else ({ Text(detail) }),
        leadingContent = {
            Avatar(community.name.take(1).uppercase(), colorIndexOf(community.id))
        },
        trailingContent = { OpensMark() },
        modifier = Modifier.clickable(onClick = open)
    )
    if (asking) AskAboutDialog(page, community) { asking = false }
}

// This phone's membership, when the community lives in this home. A home that only holds its
// copy is not where it lives, so it is asked about there and can be deleted.
@Composable
private fun rememberMembership(page: HomePage, community: HomeCommunity): JoinedCommunity? {
    val joined by rememberJoinedCommunities()
    return joined.find {
        val address = it.record.address()
        val livesHere = address.origin == page.home.origin && address.community == community.id
        livesHere && it.chats != null
    }
}

@Composable
private fun detailOf(community: HomeCommunity): String {
    val copy = stringResource(R.string.backup_copy).takeIf { community.isCopy }
    val asked = stringResource(R.string.copy_asked_unknown).takeIf { community.copyAskedBy != null }
    val ends = if (community.deletesAt > 0) {
        stringResource(R.string.home_ends_on, dayAndMonth(community.deletesAt))
    } else {
        null
    }
    return listOfNotNull(copy, ends, asked).joinToString(" · ")
}

// An admin who waits is answered first. Else deleting is offered, or keeping when planned.
@Composable
private fun AskAboutDialog(page: HomePage, community: HomeCommunity, onClose: () -> Unit) {
    val perform = rememberToasting()
    val answer: (suspend (OwnedHome) -> Unit) -> Unit = { change ->
        onClose()
        perform {
            change(OwnedHome(page.home))
            page.onChanged()
        }
    }
    when {
        community.copyAskedBy != null -> CopyAskedDialog(
            stringResource(R.string.copy_asked_unknown),
            onClose
        ) { approve -> answer { it.answerCopy(community.id, approve) } }
        community.deletesAt > 0 ->
            KeepDialog(community, onClose) { answer { it.keep(community.id) } }
        else -> DeleteHereDialog(community, onClose) { answer { it.delete(community.id) } }
    }
}

@Composable
private fun KeepDialog(community: HomeCommunity, onClose: () -> Unit, onKeep: () -> Unit) {
    val day = dayAndMonth(community.deletesAt)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(community.name) },
        text = { Text(stringResource(R.string.home_ends_on, day)) },
        confirmButton = { ActionButton(R.string.community_keep, onClick = onKeep) },
        dismissButton = { CancelButton(onClose) }
    )
}

@Composable
private fun DeleteHereDialog(community: HomeCommunity, onClose: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.delete_title, community.name)) },
        text = { if (!community.isCopy) Text(stringResource(R.string.home_delete_text)) },
        confirmButton = { LossButton(R.string.delete_action, onDelete) },
        dismissButton = { CancelButton(onClose) }
    )
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.settings_cancel)) }
}
