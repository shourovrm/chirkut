package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.chirkut.R

private val StartSteps = listOf(
    R.string.start_step_account,
    R.string.start_step_home,
    R.string.start_step_name,
    R.string.start_step_invite
)

/** How to start a community: four steps, and Begin opens [address] in the browser. */
@Composable
fun StartGuideScreen(address: String, onBack: () -> Unit) {
    val context = LocalContext.current
    StartScaffold(title = R.string.start_action_start, onBack = onBack) {
        NumberedSteps(StartSteps)
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.start_action_begin,
            onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) }
        )
    }
}
