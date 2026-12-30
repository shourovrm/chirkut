package app.chirkut.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.OwnedServer
import app.chirkut.community.Standing
import app.chirkut.community.toBase64Url
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord
import app.chirkut.ui.components.ActionButton
import app.chirkut.ui.components.Strip
import app.chirkut.ui.components.StripCard
import app.chirkut.ui.components.dayAndMonth
import app.chirkut.ui.people.ROUTE_ADMINS
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberMembers
import app.chirkut.ui.start.rememberToasting

/** Says when the community ends, with the ways to stop that. [owned] is its home if ours. */
@Composable
internal fun EndingCard(community: CommunityRecord, owned: OwnedServer?, nav: SettingsNav) {
    if (community.home.deletesAt <= 0) return
    val day = dayAndMonth(community.home.deletesAt)
    val strip = if (community.backup() == null) {
        Strip(
            R.drawable.ic_schedule,
            stringResource(R.string.community_ends_on, community.name, day),
            stringResource(R.string.community_ends_told)
        )
    } else {
        val moves = stringResource(R.string.community_moves_on, community.name, day)
        Strip(R.drawable.ic_schedule, moves, "")
    }
    StripCard(strip) { EndingButtons(community, owned, nav) }
}

@Composable
private fun EndingButtons(community: CommunityRecord, owned: OwnedServer?, nav: SettingsNav) {
    val service = rememberCommunityService()
    val perform = rememberToasting()
    val members by rememberMembers()
    val isAdmin = community.standingOf() == Standing.Admin
    val hasCopy = community.backup() != null
    if (owned != null) {
        ActionButton(R.string.community_keep) { perform { service.keepIn(owned) } }
        val own = community.keys.publicKey.toBase64Url()
        val otherAdmins = members.any { it.roleOf() == Standing.Admin && it.memberKey != own }
        if (!otherAdmins && !hasCopy) {
            FilledTonalButton(
                onClick = { nav.open(ROUTE_ADMINS) },
                shape = MaterialTheme.shapes.medium
            ) { Text(stringResource(R.string.delete_choose_admin)) }
        }
    } else if (isAdmin && !hasCopy) {
        ActionButton(R.string.community_keep_mine) { nav.open(BACKUP_HOME_ROUTE) }
    }
}

/** Names the admin [asker] who wants to keep a copy, when the phone knows them. */
@Composable
internal fun copyAskedTitle(asker: String?, members: List<MemberRecord>): String {
    val name = members.find { it.memberKey == asker }?.name
    return if (name == null) {
        stringResource(R.string.copy_asked_unknown)
    } else {
        stringResource(R.string.copy_asked, name)
    }
}

/** Asks the owner of the home [owned] about an admin who wants to keep a copy. */
@Composable
internal fun CopyRequestDialog(community: CommunityRecord, owned: OwnedServer) {
    val asker = community.home.copyAskedBy ?: return
    val service = rememberCommunityService()
    val perform = rememberToasting()
    val members by rememberMembers()
    // The record keeps the request until the home has answered, so the dialog closes first.
    var closed by remember(asker) { mutableStateOf(false) }
    if (closed) return
    CopyAskedDialog(copyAskedTitle(asker, members), onClose = { closed = true }) { approve ->
        closed = true
        perform { service.answerCopy(owned, approve) }
    }
}

/** The question under [title]; [answer] hears whether the copy may be made. */
@Composable
internal fun CopyAskedDialog(title: String, onClose: () -> Unit, answer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(stringResource(R.string.copy_asked_text)) },
        confirmButton = { ActionButton(R.string.copy_allow) { answer(true) } },
        dismissButton = {
            TextButton(onClick = { answer(false) }) {
                Text(stringResource(R.string.copy_not_now))
            }
        }
    )
}
