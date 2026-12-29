package app.chirkut.ui.people

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.qr.QrCode
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing

private const val GROUP_SIZE = 5
private const val COLUMNS = 4

/** Where the back arrow and the two buttons of the security code screen lead. */
data class SecurityCodeActions(
    val onBack: () -> Unit,
    val onScan: () -> Unit,
    val onNumbersMatch: () -> Unit
)

@Composable
fun SecurityCodeScreen(
    memberKey: String,
    actions: SecurityCodeActions,
    scanFailed: Boolean = false
) {
    val check = rememberSecurityCheck(memberKey)
    Scaffold(
        topBar = { BackTopBar(actions.onBack, stringResource(R.string.people_verify)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Spacing.dp16)
        ) {
            if (check != null) CodeAndNumbers(check, scanFailed, Modifier.weight(1f))
            Button(
                onClick = actions.onScan,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_qr_code_scanner),
                    contentDescription = null
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.people_scan_code))
            }
            TextButton(onClick = actions.onNumbersMatch, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.people_numbers_match))
            }
        }
    }
}

@Composable
private fun CodeAndNumbers(check: SecurityCheck, scanFailed: Boolean, modifier: Modifier) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp24)
    ) {
        QrCode(check.number, Modifier.size(PeopleSizes.qrBlock))
        SecurityNumber(check.number)
        if (scanFailed) ScanFailed()
        Text(
            text = stringResource(R.string.people_security_hint, check.name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ScanFailed() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error
        )
        Text(stringResource(R.string.phone_code_mismatch))
    }
}

// Twelve groups of five digits in four columns. Tabular figures keep the columns straight.
@Composable
private fun SecurityNumber(digits: String) {
    val style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        for (rowOfGroups in digits.chunked(GROUP_SIZE).chunked(COLUMNS)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
                for (group in rowOfGroups) {
                    Text(group, style = style)
                }
            }
        }
    }
}
