package app.chirkut.ui.people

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.ContactCode
import app.chirkut.community.ownContactCode
import app.chirkut.qr.QrCode
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing

/** This person's own contact code, for someone in another community to scan or open. */
@Composable
fun MyCodeScreen(onBack: () -> Unit) {
    val service = rememberCommunityService()
    val code by produceState<ContactCode?>(initialValue = null, service) {
        value = service.ownContactCode()
    }
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.contact_my_code)) }) { padding ->
        code?.let { CodeToShare(it, Modifier.padding(padding)) }
    }
}

@Composable
private fun CodeToShare(code: ContactCode, modifier: Modifier) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.contact_share_text, code.name, code.text())
    Column(modifier.fillMaxSize().padding(Spacing.dp16)) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            QrCode(code.text(), Modifier.size(PeopleSizes.qrBlock))
            Text(code.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.contact_my_code_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Button(
            onClick = { context.startActivity(shareIntent(shareText)) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(painter = painterResource(R.drawable.ic_share), contentDescription = null)
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.people_share_link))
        }
    }
}
