package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

private val JoinSteps = listOf(
    R.string.join_step_ask,
    R.string.join_step_scan,
    R.string.join_step_wait
)

/** How to join: three steps, then the code scanner or a pasted link. */
@Composable
fun JoinGuideScreen(onBack: () -> Unit, onScan: () -> Unit, onPasteLink: () -> Unit) {
    StartScaffold(title = R.string.action_join_community, onBack = onBack) {
        NumberedSteps(JoinSteps)
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onScan,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_qr_code_scanner),
                contentDescription = null
            )
            Spacer(Modifier.width(Spacing.dp8))
            Text(stringResource(R.string.join_action_scan))
        }
        TextButton(onClick = onPasteLink, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.join_action_paste))
        }
    }
}
