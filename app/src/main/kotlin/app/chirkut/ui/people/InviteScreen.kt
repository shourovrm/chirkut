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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.InviteLifetime
import app.chirkut.community.InvitePeople
import app.chirkut.community.InviteTerms
import app.chirkut.community.Problem
import app.chirkut.qr.QrCode
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.update.LATEST_APK
import app.chirkut.update.LATEST_RELEASE
import kotlinx.coroutines.launch

@Composable
fun InviteScreen(onBack: () -> Unit) {
    var lifetime by rememberSaveable { mutableStateOf(InviteLifetime.Day) }
    var people by rememberSaveable { mutableStateOf(InvitePeople.One) }
    val invite = rememberInvite(InviteTerms(lifetime, people))
    val onChoose: (InviteTerms) -> Unit = { terms ->
        lifetime = terms.lifetime
        people = terms.people
    }
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.action_invite)) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (invite) {
                is InviteState.Ready -> InviteContent(invite, onChoose)
                InviteState.Making -> MakingInvite(InviteTerms(lifetime, people), onChoose)
                InviteState.AdminsOnly -> Notice(R.string.phone_admin_only_invite)
                is InviteState.Failed -> FailedInvite(
                    invite.problem,
                    InviteTerms(lifetime, people),
                    onChoose
                )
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
private fun InviteContent(invite: InviteState.Ready, onChoose: (InviteTerms) -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        TermsChoices(invite.terms, onChoose)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            QrCode(invite.link, Modifier.size(PeopleSizes.qrBlock))
            Text(invite.communityName, style = MaterialTheme.typography.titleMedium)
            TermsNotes(invite.terms)
        }
        InviteButtons(invite)
    }
}

// The choices stay on screen while the new link is made, so the person sees what was chosen.
@Composable
private fun MakingInvite(terms: InviteTerms, onChoose: (InviteTerms) -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        TermsChoices(terms, onChoose)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
    }
}

// The choices stay, because another choice may work where this one did not.
@Composable
private fun FailedInvite(problem: Problem, terms: InviteTerms, onChoose: (InviteTerms) -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.dp16)) {
        TermsChoices(terms, onChoose)
        Box(Modifier.weight(1f).fillMaxWidth()) { Notice(problem.message) }
    }
}

@Composable
private fun TermsNotes(terms: InviteTerms) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        val works = when (terms.people) {
            InvitePeople.One -> R.string.people_invite_works
            InvitePeople.Group -> R.string.people_invite_works_group
        }
        val lifetime = stringResource(terms.lifetime.label())
        Text(
            text = stringResource(works, lifetime),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.people_invite_replaces),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun InviteButtons(invite: InviteState.Ready) {
    val context = LocalContext.current
    val linkText = stringResource(
        R.string.people_invite_link_text,
        invite.communityName,
        invite.link
    )
    val linkAndAppText = stringResource(
        R.string.people_invite_text,
        invite.communityName,
        invite.link,
        LATEST_APK,
        LATEST_RELEASE
    )
    Button(
        onClick = { context.startActivity(shareIntent(linkAndAppText)) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(painter = painterResource(R.drawable.ic_share), contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.people_share_link_and_app))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        FilledTonalButton(
            onClick = { context.startActivity(shareIntent(linkText)) },
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(stringResource(R.string.people_share_link))
        }
        CopyLinkButton(invite.link, Modifier.weight(1f))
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
