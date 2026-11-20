package app.chirkut.ui.people

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.qr.QrCode
import app.chirkut.sample.SampleData
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun InviteScreen(onBack: () -> Unit) {
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.action_invite)) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Spacing.dp16)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
            ) {
                QrCode(PeopleSample.INVITE_LINK, Modifier.size(PeopleSizes.qrBlock))
                Text(SampleData.COMMUNITY_NAME, style = MaterialTheme.typography.titleMedium)
            }
            InviteButtons()
        }
    }
}

@Composable
private fun InviteButtons() {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val inviteText = stringResource(
        R.string.people_invite_text,
        SampleData.COMMUNITY_NAME,
        PeopleSample.INVITE_LINK
    )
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
            val link = ClipData.newPlainText(null, PeopleSample.INVITE_LINK)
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
