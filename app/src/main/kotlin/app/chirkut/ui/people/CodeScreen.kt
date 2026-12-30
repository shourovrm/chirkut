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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.ContactCode
import app.chirkut.community.ownContactCode
import app.chirkut.qr.QrCode
import app.chirkut.qr.QrScanner
import app.chirkut.ui.components.Segments
import app.chirkut.ui.settings.Choice
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing

/** Opens on [first]. [onScanned] gets the text of the code that was scanned. */
@Composable
fun CodeScreen(first: CodeSide, onScanned: (String) -> Unit, onBack: () -> Unit) {
    var side by rememberSaveable { mutableStateOf(first) }
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.code)) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            Segments(Choice(CodeSide.entries, side) { side = it }) {
                Text(stringResource(it.label))
            }
            when (side) {
                CodeSide.Scan -> QrScanner(onScanned, Modifier.fillMaxSize().clipToBounds())
                CodeSide.Mine -> OwnCode()
            }
        }
    }
}

/** This person's own contact code, for someone in another community to scan or open. */
@Composable
private fun OwnCode() {
    val service = rememberCommunityService()
    val context = LocalContext.current
    val own by produceState<ContactCode?>(initialValue = null, service) {
        value = service.ownContactCode()
    }
    val code = own ?: return
    val shareText = stringResource(R.string.contact_share_text, code.name, code.text())
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            QrCode(code.text(), Modifier.size(PeopleSizes.qrBlock))
            Text(code.name, style = MaterialTheme.typography.titleMedium)
        }
        ShareButton { context.startActivity(shareIntent(shareText)) }
    }
}

/** The one filled button of a page whose code or link can be sent. */
@Composable
internal fun ShareButton(
    label: String = stringResource(R.string.conversation_share),
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(painter = painterResource(R.drawable.ic_share), contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(label)
    }
}
