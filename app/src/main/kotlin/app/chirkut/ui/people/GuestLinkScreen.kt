package app.chirkut.ui.people

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.GuestLifetime
import app.chirkut.community.GuestLink
import app.chirkut.community.guestLink
import app.chirkut.qr.QrCode
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.update.APK_MOST_PHONES
import app.chirkut.update.APK_OLDER_PHONES
import kotlinx.coroutines.launch

/** Makes a link that lets a person in no community chat with this member for a while. */
@Composable
fun GuestLinkScreen(onBack: () -> Unit) {
    val service = rememberCommunityService()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lifetime by rememberSaveable { mutableStateOf(GuestLifetime.Week) }
    var link by remember { mutableStateOf<GuestLink?>(null) }
    var busy by remember { mutableStateOf(false) }
    val create: () -> Unit = {
        scope.launch {
            busy = true
            try {
                link = service.guestLink(lifetime)
            } catch (refused: CommunityException) {
                Toast.makeText(context, refused.problem.message, Toast.LENGTH_LONG).show()
            }
            busy = false
        }
    }
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.guest_link)) }) { padding ->
        Box(Modifier.padding(padding)) {
            GuestLinkContent(
                state = GuestLinkState(lifetime, link, busy),
                onChoose = {
                    lifetime = it
                    link = null
                },
                onCreate = create
            )
        }
    }
}

private class GuestLinkState(val lifetime: GuestLifetime, val link: GuestLink?, val busy: Boolean)

@Composable
private fun GuestLinkContent(
    state: GuestLinkState,
    onChoose: (GuestLifetime) -> Unit,
    onCreate: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.guest_hint),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        LifetimeChoices(state.lifetime, onChoose)
        if (state.link == null) {
            Button(
                onClick = onCreate,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) { Text(stringResource(R.string.guest_create)) }
        } else {
            MadeLink(state.link, state.lifetime)
        }
    }
}

@Composable
private fun LifetimeChoices(selected: GuestLifetime, onChoose: (GuestLifetime) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        for (choice in GuestLifetime.entries) {
            FilterChip(
                selected = choice == selected,
                onClick = { onChoose(choice) },
                label = { Text(stringResource(choice.label())) },
                shape = MaterialTheme.shapes.small
            )
        }
    }
}

@Composable
private fun MadeLink(link: GuestLink, lifetime: GuestLifetime) {
    val context = LocalContext.current
    val shareText = stringResource(
        R.string.guest_share_text,
        link.member.name,
        link.text(),
        APK_MOST_PHONES,
        APK_OLDER_PHONES
    )
    QrCode(link.text(), Modifier.size(PeopleSizes.qrBlock))
    Text(
        text = stringResource(R.string.guest_works, stringResource(lifetime.label())),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center
    )
    Button(
        onClick = { context.startActivity(shareIntent(shareText)) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) { Text(stringResource(R.string.people_share_link)) }
}

@StringRes
private fun GuestLifetime.label(): Int = when (this) {
    GuestLifetime.Day -> R.string.guest_day
    GuestLifetime.Week -> R.string.guest_week
    GuestLifetime.Month -> R.string.guest_month
}
