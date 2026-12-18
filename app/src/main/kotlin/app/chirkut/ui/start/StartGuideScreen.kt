package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import kotlinx.coroutines.launch

private val StartSteps = listOf(
    R.string.start_step_account,
    R.string.start_step_home,
    R.string.start_step_name,
    R.string.start_step_invite
)

/** How to start a community: four steps, and Begin opens Cloudflare in the browser. */
@Composable
fun StartGuideScreen(onBack: () -> Unit, onScan: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val setup = rememberHomeSetup()
    StartScaffold(title = R.string.start_action_start, onBack = onBack) {
        NumberedSteps(StartSteps)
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
    }
}
