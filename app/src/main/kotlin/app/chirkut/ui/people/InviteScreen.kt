package app.chirkut.ui.people

import android.content.ClipData
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.InvitePeople
import app.chirkut.community.OpenInvite
import app.chirkut.community.Problem
import app.chirkut.qr.QrCode
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.update.APK_MOST_PHONES
import app.chirkut.update.APK_OLDER_PHONES
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/** The invite link as a code to show and a message to share. Only New link makes another one. */
@Composable
fun InviteScreen(onBack: () -> Unit) {
    val inviting = rememberInviting()
    val community by rememberCommunity()
    val title = stringResource(R.string.people_invite_to, community?.name.orEmpty())
    var choosing by rememberSaveable { mutableStateOf(false) }
    val onNewLink = { choosing = true }
    Scaffold(topBar = { BackTopBar(onBack, title) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val state = inviting.state) {
                is InviteState.Ready -> InviteContent(state, onNewLink)
                InviteState.Making -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                InviteState.AdminsOnly -> Notice(R.string.phone_admin_only_invite)
                is InviteState.Failed -> FailedInvite(state.problem, onNewLink)
            }
        }
    }
    if (choosing) {
        NewLinkSheet(
            onMake = { terms ->
                choosing = false
                inviting.makeNew(terms)
            },
            onDismiss = { choosing = false }
        )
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
private fun InviteContent(ready: InviteState.Ready, onNewLink: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            QrCode(ready.invite.link, Modifier.size(PeopleSizes.qrBlock))
            InviteNotes(ready.invite)
        }
        ShareInviteButton(ready)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
            CopyLinkButton(ready.invite.link, Modifier.weight(1f))
            NewLinkButton(onNewLink, Modifier.weight(1f))
        }
    }
}

// New link stays, because a link for one person may work where one for a group did not.
@Composable
private fun FailedInvite(problem: Problem, onNewLink: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        Box(Modifier.weight(1f).fillMaxWidth()) { Notice(problem.message) }
        NewLinkButton(onNewLink, Modifier.fillMaxWidth())
    }
}

@Composable
private fun InviteNotes(invite: OpenInvite) {
    val works = when (invite.people) {
        InvitePeople.One -> R.string.people_invite_works
        InvitePeople.Group -> R.string.people_invite_works_group
    }
    Text(
        text = stringResource(works, shortEnd(invite.endsAt)),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center
    )
}

/** The time of a link that ends today, the day of any other. */
private fun shortEnd(endsAt: Long): String {
    val ends = Instant.ofEpochMilli(endsAt).atZone(ZoneId.systemDefault())
    val pattern = if (ends.toLocalDate() == LocalDate.now()) "H:mm" else "d MMM"
    return ends.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

@Composable
private fun ShareInviteButton(ready: InviteState.Ready) {
    val context = LocalContext.current
    val message = stringResource(
        R.string.people_invite_text,
        ready.communityName,
        ready.invite.link,
        APK_MOST_PHONES,
        APK_OLDER_PHONES
    )
    val label = stringResource(R.string.people_share_link, ready.communityName)
    ShareButton(label) { context.startActivity(shareIntent(message)) }
}

@Composable
private fun NewLinkButton(onClick: () -> Unit, modifier: Modifier) {
    FilledTonalButton(onClick, modifier, shape = MaterialTheme.shapes.medium) {
        Text(stringResource(R.string.people_new_link))
    }
}

@Composable
private fun CopyLinkButton(link: String, modifier: Modifier) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    FilledTonalButton(
        onClick = {
            val copied = ClipData.newPlainText(null, link)
            scope.launch { clipboard.setClipEntry(ClipEntry(copied)) }
        },
        modifier = modifier,
        shape = MaterialTheme.shapes.medium
    ) {
        Text(stringResource(R.string.people_copy_link))
    }
}

// Opens the Android share sheet with a text that carries a link.
internal fun shareIntent(text: String): Intent {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    return Intent.createChooser(send, null)
}
