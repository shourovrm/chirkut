package app.chirkut.ui.people

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

private data class RowContent(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val supporting: String? = null
)

/** What the profile screen needs to know about the member and the person looking. */
// No admin may remove or demote the founder, so their profile offers neither.
private class MemberFacts(
    val verifiedOn: String?,
    val isAdmin: Boolean,
    val viewerMayChange: Boolean
)

/** A member's profile. onChange runs after the person confirmed one of the steps. */
@Composable
fun MemberProfileScreen(memberId: Int, actions: MemberActions, onChange: (MemberChange) -> Unit) {
    val roster = rememberRoster()
    val member = roster.member(memberId)
    val facts = MemberFacts(
        roster.verifiedOn(memberId),
        roster.isAdmin(memberId),
        roster.viewerIsAdmin && memberId != roster.founder
    )
    var asking by rememberSaveable { mutableStateOf<MemberChange?>(null) }
    Scaffold(topBar = { BackTopBar(actions.onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProfileHeader(member, roster.about(memberId))
            ProfileButtons(actions)
            MemberRows(facts, actions.onSecurityCode, onAsk = { asking = it })
        }
    }
    asking?.let { change ->
        ChangeDialog(change, member.name) { confirmed ->
            if (confirmed) onChange(change)
            asking = null
        }
    }
}

@Composable
private fun ProfileHeader(member: Member, about: String) {
    Column(
        modifier = Modifier.padding(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MemberAvatar(member, Sizes.largeAvatar)
        Spacer(Modifier.height(Spacing.dp16))
        Text(member.name, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = about,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileButtons(actions: MemberActions) {
    Row(
        modifier = Modifier.padding(bottom = Spacing.dp16),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp24)
    ) {
        ProfileButton(R.drawable.ic_chat, R.string.people_message, actions.onMessage)
        ProfileButton(R.drawable.ic_call, R.string.action_call, actions.onCall)
        ProfileButton(R.drawable.ic_videocam, R.string.people_video, actions.onVideo)
    }
}

@Composable
private fun ProfileButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(Spacing.dp56),
            shape = MaterialTheme.shapes.medium,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(painter = painterResource(icon), contentDescription = null)
        }
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun MemberRows(
    facts: MemberFacts,
    onSecurityCode: () -> Unit,
    onAsk: (MemberChange) -> Unit
) {
    SecurityRow(facts.verifiedOn, onSecurityCode)
    val off = stringResource(R.string.people_off)
    InfoRow(RowContent(R.drawable.ic_timer, R.string.people_disappearing, off), onClick = {})
    NotificationsRow()
    ChangeRow(MemberChange.Block, onAsk)
    ChangeRow(MemberChange.Report, onAsk)
    if (facts.viewerMayChange) {
        val adminChange = if (facts.isAdmin) MemberChange.RemoveAdmin else MemberChange.MakeAdmin
        ChangeRow(adminChange, onAsk)
        ChangeRow(MemberChange.RemoveFromCommunity, onAsk)
    }
}

@Composable
private fun SecurityRow(verifiedOn: String?, onClick: () -> Unit) {
    val content = if (verifiedOn == null) {
        RowContent(R.drawable.ic_qr_code, R.string.people_security_code)
    } else {
        val scanned = stringResource(R.string.people_scanned_on, verifiedOn)
        RowContent(R.drawable.ic_verified_user, R.string.verified, scanned)
    }
    InfoRow(content, onClick)
}

@Composable
private fun NotificationsRow() {
    var on by rememberSaveable { mutableStateOf(true) }
    val value = stringResource(if (on) R.string.people_on else R.string.people_off)
    InfoRow(
        RowContent(R.drawable.ic_notifications, R.string.people_notifications, value),
        onClick = { on = !on }
    )
}

@Composable
private fun InfoRow(content: RowContent, onClick: () -> Unit) {
    val supporting = content.supporting
    ListItem(
        headlineContent = { Text(stringResource(content.label)) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = if (supporting == null) {
            null
        } else {
            { Text(supporting) }
        },
        leadingContent = {
            Icon(
                painter = painterResource(content.icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@Composable
private fun ChangeRow(change: MemberChange, onAsk: (MemberChange) -> Unit) {
    val tint = if (change.destructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    ListItem(
        headlineContent = { Text(stringResource(change.label)) },
        modifier = Modifier.clickable { onAsk(change) },
        leadingContent = {
            Icon(painter = painterResource(change.icon), contentDescription = null, tint = tint)
        }
    )
}

@Composable
private fun ChangeDialog(change: MemberChange, name: String, answer: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = { answer(false) },
        confirmButton = {
            TextButton(onClick = { answer(true) }) { Text(stringResource(change.label)) }
        },
        dismissButton = {
            TextButton(onClick = { answer(false) }) { Text(stringResource(R.string.people_cancel)) }
        },
        title = { Text(stringResource(change.title, name)) },
        text = { Text(stringResource(change.body)) }
    )
}
