package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
fun YourHomeScreen(
    onBack: () -> Unit,
    onContinue: (address: String, ownerCode: String) -> Unit,
    state: FormState
) {
    var address by rememberSaveable { mutableStateOf("") }
    var ownerCode by rememberSaveable { mutableStateOf("") }
    StartScaffold(title = R.string.your_home_title, onBack = onBack) {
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
            onClick = { onContinue(address, ownerCode.trim()) },
            enabled = address.isNotBlank() && ownerCode.isNotBlank() && !state.busy
        )
    }
}
