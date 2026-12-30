package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R

/** Asks for the address and owner code of a home this phone did not set up. */
@Composable
fun YourHomeScreen(actions: YourHomeActions, state: FormState) {
    var address by rememberSaveable { mutableStateOf("") }
    var ownerCode by rememberSaveable { mutableStateOf("") }
    StartScaffold(title = R.string.your_home_title, onBack = actions.onBack) {
        Text(
            text = stringResource(R.string.your_home_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StartField(address, onChange = { address = it }, label = R.string.your_home_address)
        StartField(ownerCode, onChange = { ownerCode = it }, label = R.string.home_owner_code)
        state.problem?.let { ProblemLine(it) }
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.home_continue,
            onClick = { actions.onContinue(address, ownerCode.trim()) },
            enabled = address.isNotBlank() && ownerCode.isNotBlank() && !state.busy
        )
        // The setup page shows a code that opens the next step on this phone.
        if (actions.onScan != null) {
            TextButton(onClick = actions.onScan, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.join_action_scan))
            }
        }
    }
}

/** What the buttons of Your home do. [onScan] is null where no community is to be started. */
class YourHomeActions(
    val onBack: () -> Unit,
    val onScan: (() -> Unit)?,
    val onContinue: (address: String, ownerCode: String) -> Unit
)
