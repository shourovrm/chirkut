package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_CLIENT_ID
import kotlinx.coroutines.launch

// The app sets the home up itself once it is registered with Cloudflare.
private val StartSteps = listOf(
    R.string.start_step_sign_in,
    R.string.start_step_wait,
    R.string.start_step_name_it,
    R.string.start_step_invite
)

// Until then the person sets the home up by hand in the browser.
private val StartStepsByHand = listOf(
    R.string.start_step_account,
    R.string.start_step_home,
    R.string.start_step_name,
    R.string.start_step_invite
)

/** How to start a community: the steps, what it needs, and Begin opens Cloudflare. */
@Composable
fun StartGuideScreen(onBack: () -> Unit, onScan: () -> Unit, onUseHome: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val setup = rememberHomeSetup()
    StartScaffold(title = R.string.start_action_start, onBack = onBack) {
        NumberedSteps(if (CLOUDFLARE_CLIENT_ID.isEmpty()) StartStepsByHand else StartSteps)
        Text(
            text = stringResource(R.string.start_needs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.start_action_begin,
            onClick = {
                scope.launch {
                    val page = Uri.parse(setup.begin())
                    context.startActivity(Intent(Intent.ACTION_VIEW, page))
                }
            }
        )
        // The setup page shows a code that opens the next step on this phone.
        TextButton(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.join_action_scan))
        }
        // A phone that did not set its home up has nothing saved to ask from.
        TextButton(onClick = onUseHome, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.start_action_use_home))
        }
    }
}
