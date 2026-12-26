package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_CLIENT_ID

// The app sets the home up itself once it is registered with Cloudflare.
private val StartSteps = listOf(
    R.string.start_step_sign_in,
    R.string.start_step_wait,
    R.string.start_step_name_it,
    R.string.start_step_invite
)

// Until then the person makes a code at Cloudflare that lets the app do it.
private val StartStepsWithCode = listOf(
    R.string.start_step_sign_in,
    R.string.start_step_make_code,
    R.string.start_step_paste_code,
    R.string.start_step_name_it,
    R.string.start_step_invite
)

/** What the start guide leads to. [onPasteCode] takes the code made at Cloudflare. */
class StartGuideActions(
    val onBack: () -> Unit,
    val onPasteCode: () -> Unit,
    val onScan: () -> Unit,
    val onUseHome: () -> Unit
)

/** How to start a community: the steps, what it needs, and Begin opens Cloudflare. */
@Composable
fun StartGuideScreen(actions: StartGuideActions) {
    val openCloudflare = rememberOpenCloudflare()
    StartScaffold(title = R.string.start_guide_title, onBack = actions.onBack) {
        NumberedSteps(if (CLOUDFLARE_CLIENT_ID.isEmpty()) StartStepsWithCode else StartSteps)
        Text(
            text = stringResource(R.string.start_needs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.start_action_begin,
            onClick = {
                openCloudflare()
                // The next step waits here for the person to come back from the browser.
                if (CLOUDFLARE_CLIENT_ID.isEmpty()) actions.onPasteCode()
            }
        )
        // The setup page shows a code that opens the next step on this phone.
        TextButton(onClick = actions.onScan, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.join_action_scan))
        }
        // A phone that did not set its home up has nothing saved to ask from.
        TextButton(onClick = actions.onUseHome, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.start_action_use_home))
        }
    }
}
