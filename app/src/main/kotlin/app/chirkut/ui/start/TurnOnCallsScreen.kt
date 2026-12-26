package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_CALLS_PAGE
import app.chirkut.community.CLOUDFLARE_CLIENT_ID

private val CallSteps = listOf(
    R.string.code_step_sign_in,
    R.string.calls_step_activate,
    R.string.calls_step_return
)

/**
 * The steps to activate Cloudflare's relay for calls. Only the person can do it, because
 * Cloudflare asks for a card. A home works without it, so Continue is always open.
 */
@Composable
fun TurnOnCallsScreen(onBack: () -> Unit, onPasteCode: () -> Unit) {
    val openCallsPage = rememberOpenCallsPage()
    val openCloudflare = rememberOpenCloudflare()
    StartScaffold(title = R.string.calls_title, onBack = onBack) {
        NumberedSteps(CallSteps)
        HomeNote(R.string.calls_hint)
        Spacer(Modifier.weight(1f))
        StartButton(label = R.string.code_open_cloudflare, onClick = openCallsPage)
        TextButton(
            onClick = {
                openCloudflare()
                // The next step waits here for the person to come back from the browser.
                if (CLOUDFLARE_CLIENT_ID.isEmpty()) onPasteCode()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.home_continue))
        }
    }
}

/** Opens the page of Cloudflare where its relay for calls is activated. */
@Composable
fun rememberOpenCallsPage(): () -> Unit {
    val context = LocalContext.current
    return {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CLOUDFLARE_CALLS_PAGE)))
    }
}
