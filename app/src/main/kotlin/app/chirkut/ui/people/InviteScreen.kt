package app.chirkut.ui.people

import android.content.ClipData
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.InviteLifetime
import app.chirkut.qr.QrCode
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun InviteScreen(onBack: () -> Unit) {
    var lifetime by rememberSaveable { mutableStateOf(InviteLifetime.Day) }
    val invite = rememberInvite(lifetime)
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.action_invite)) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (invite) {
                is InviteState.Ready -> InviteContent(invite) { lifetime = it }
                InviteState.Making -> MakingInvite(lifetime) { lifetime = it }
                InviteState.AdminsOnly -> Notice(R.string.phone_admin_only_invite)
                is InviteState.Failed -> Notice(invite.problem.message)
            }
        }
    }
}

@Composable
private fun BoxScope.Notice(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        modifier = Modifier
            .align(Alignment.Center)
            .padding(Spacing.dp16),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun InviteContent(invite: InviteState.Ready, onChoose: (InviteLifetime) -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        LifetimeChoices(invite.lifetime, onChoose)
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            QrCode(invite.link, Modifier.size(PeopleSizes.qrBlock))
            Text(invite.communityName, style = MaterialTheme.typography.titleMedium)
            LifetimeNotes(invite.lifetime)
        }
        InviteButtons(invite)
    }
}

// The choices stay on screen while the new link is made, so the person sees what was chosen.
@Composable
private fun MakingInvite(lifetime: InviteLifetime, onChoose: (InviteLifetime) -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        LifetimeChoices(lifetime, onChoose)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun LifetimeChoices(selected: InviteLifetime, onChoose: (InviteLifetime) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.CenterHorizontally)
    ) {
        for (lifetime in InviteLifetime.entries) {
            FilterChip(
                selected = lifetime == selected,
                onClick = { onChoose(lifetime) },
                label = { Text(stringResource(lifetime.label())) },
                shape = MaterialTheme.shapes.small
            )
        }
    }
}

@Composable
private fun LifetimeNotes(lifetime: InviteLifetime) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        val works = stringResource(R.string.people_invite_works, stringResource(lifetime.label()))
        Text(works, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(R.string.people_invite_replaces),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@StringRes
private fun InviteLifetime.label(): Int = when (this) {
    InviteLifetime.Hour -> R.string.people_invite_hour
    InviteLifetime.Day -> R.string.people_invite_day
    InviteLifetime.Week -> R.string.people_invite_week
}

@Composable
private fun InviteButtons(invite: InviteState.Ready) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val inviteText = stringResource(R.string.people_invite_text, invite.communityName, invite.link)
    Button(
        onClick = { context.startActivity(shareIntent(inviteText)) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(painter = painterResource(R.drawable.ic_share), contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.people_share_link))
    }
    TextButton(
        onClick = {
            val link = ClipData.newPlainText(null, invite.link)
            scope.launch { clipboard.setClipEntry(ClipEntry(link)) }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.people_copy_link))
    }
}

// Opens the Android share sheet with the invite text.
private fun shareIntent(inviteText: String): Intent {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, inviteText)
    return Intent.createChooser(send, null)
}
