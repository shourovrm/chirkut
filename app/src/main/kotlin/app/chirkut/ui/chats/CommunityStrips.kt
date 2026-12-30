package app.chirkut.ui.chats

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.JoinedCommunity
import app.chirkut.community.OwnedServer
import app.chirkut.community.Standing
import app.chirkut.community.canAddBackup
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.LossButton
import app.chirkut.ui.components.Strip
import app.chirkut.ui.components.StripBar
import app.chirkut.ui.components.StripCard
import app.chirkut.ui.components.dayAndMonth
import app.chirkut.ui.conversation.BarIconButton
import app.chirkut.ui.settings.BACKUP_HOME_ROUTE
import app.chirkut.ui.settings.COMMUNITY_ROUTE
import app.chirkut.ui.settings.copyAskedTitle
import app.chirkut.ui.start.rememberMembers
import app.chirkut.ui.start.rememberOwnedHomes
import app.chirkut.ui.start.rememberToasting

/** What a community has to tell above the chats. */
internal enum class CommunityNews { Gone, Ending, CopyAsked, Moved, CopyHint }

/** Who looks: whether this phone owns the home, and may put a copy of the community. */
internal class NewsViewer(val ownsHome: Boolean, val mayKeepCopy: Boolean)

/** The one thing to tell about the community of [record], the most pressing first. */
internal fun communityNews(record: CommunityRecord, viewer: NewsViewer): CommunityNews? {
    val home = record.home
    return when {
        home.gone -> CommunityNews.Gone
        home.deletesAt > 0 -> CommunityNews.Ending
        viewer.ownsHome && home.copyAskedBy != null -> CommunityNews.CopyAsked
        home.moveNotice -> CommunityNews.Moved
        viewer.mayKeepCopy && record.backup() == null && !home.copyHintSeen ->
            CommunityNews.CopyHint
        else -> null
    }
}

/** At most one strip for each of the [listed] communities. */
internal fun LazyListScope.communityStrips(
    listed: List<JoinedCommunity>,
    onOpen: (community: JoinedCommunity, route: String) -> Unit
) {
    items(listed, key = { "news " + it.record.id }) { community ->
        CommunityStrip(community) { route -> onOpen(community, route) }
    }
}

@Composable
private fun CommunityStrip(community: JoinedCommunity, onOpen: (route: String) -> Unit) {
    val record = community.record
    val homes by rememberOwnedHomes()
    val members by rememberMembers(community.service)
    // Read first, so an owner is not told for a moment what only others are.
    val owned = homes?.find { it.origin == record.address().origin }
    if (homes == null) return
    val admins = members.count { it.roleOf() == Standing.Admin }
    val mayKeepCopy = canAddBackup(
        record.standingOf(),
        admins,
        record.home.recordCount > 0,
        record.home.deletesAt > 0
    )
    when (communityNews(record, NewsViewer(owned != null, mayKeepCopy))) {
        CommunityNews.Gone -> GoneStrip(community)
        CommunityNews.Ending -> EndingStrip(community, owned, onOpen)
        CommunityNews.CopyAsked -> CopyAskedStrip(community) { onOpen(COMMUNITY_ROUTE) }
        CommunityNews.Moved -> MovedStrip(community)
        CommunityNews.CopyHint -> CopyHintStrip(community) { onOpen(BACKUP_HOME_ROUTE) }
        null -> Unit
    }
}

@Composable
private fun GoneStrip(community: JoinedCommunity) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val strip = Strip(
        R.drawable.ic_delete,
        stringResource(R.string.community_deleted, community.record.name),
        stringResource(R.string.community_deleted_line)
    )
    StripCard(strip) {
        ActionButton(R.string.community_remove) { asking = true }
    }
    if (asking) RemoveFromPhoneDialog(community) { asking = false }
}

@Composable
private fun RemoveFromPhoneDialog(community: JoinedCommunity, onClose: () -> Unit) {
    val perform = rememberToasting()
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(stringResource(R.string.community_remove_title, community.record.name))
        },
        text = { Text(stringResource(R.string.community_remove_text)) },
        confirmButton = {
            LossButton(R.string.people_remove) {
                onClose()
                perform { community.service.removeFromPhone() }
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.settings_cancel)) }
        }
    )
}

@Composable
private fun EndingStrip(
    community: JoinedCommunity,
    owned: OwnedServer?,
    onOpen: (route: String) -> Unit
) {
    val record = community.record
    val day = dayAndMonth(record.home.deletesAt)
    if (record.backup() != null) {
        val title = stringResource(R.string.community_moves_on, record.name, day)
        StripCard(Strip(R.drawable.ic_schedule, title, "")) {}
        return
    }
    val strip = Strip(
        R.drawable.ic_schedule,
        endingTitle(community),
        stringResource(R.string.community_ends_line, day)
    )
    StripCard(strip) { EndingButton(community, owned, onOpen) }
}

@Composable
private fun endingTitle(community: JoinedCommunity): String {
    val members by rememberMembers(community.service)
    val record = community.record
    val name = members.find { it.memberKey == record.home.deletedBy }?.name
    return if (name == null) {
        stringResource(R.string.community_ending, record.name)
    } else {
        stringResource(R.string.community_is_deleting, name, record.name)
    }
}

@Composable
private fun EndingButton(
    community: JoinedCommunity,
    owned: OwnedServer?,
    onOpen: (route: String) -> Unit
) {
    val perform = rememberToasting()
    if (owned != null) {
        ActionButton(R.string.community_keep) { perform { community.service.keepIn(owned) } }
    } else if (community.record.standingOf() == Standing.Admin) {
        ActionButton(R.string.community_keep_mine) { onOpen(BACKUP_HOME_ROUTE) }
    }
}

@Composable
private fun CopyAskedStrip(community: JoinedCommunity, onReview: () -> Unit) {
    val members by rememberMembers(community.service)
    val record = community.record
    val title = copyAskedTitle(record.home.copyAskedBy, members)
    StripCard(Strip(R.drawable.ic_content_copy, title, record.name)) {
        ActionButton(R.string.copy_review, onClick = onReview)
    }
}

@Composable
private fun MovedStrip(community: JoinedCommunity) {
    val perform = rememberToasting()
    val strip = Strip(
        R.drawable.ic_home,
        stringResource(R.string.community_moved, community.record.name),
        stringResource(R.string.community_moved_line)
    )
    StripCard(strip) {
        ActionButton(R.string.action_ok) { perform { community.service.homes.dismissNotice() } }
    }
}

@Composable
private fun CopyHintStrip(community: JoinedCommunity, onClick: () -> Unit) {
    val perform = rememberToasting()
    val strip = Strip(
        R.drawable.ic_content_copy,
        stringResource(R.string.copy_hint_title, community.record.name),
        stringResource(R.string.copy_hint_line)
    )
    StripBar(strip, onClick) {
        BarIconButton(R.drawable.ic_close, R.string.settings_close) {
            perform { community.service.homes.dismissCopyHint() }
        }
    }
}
