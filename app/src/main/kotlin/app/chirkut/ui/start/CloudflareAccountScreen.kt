package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_SIGN_UP_PAGE

private val AccountSteps = listOf(
    GuideStep(R.string.account_step_sign_up),
    GuideStep(R.string.account_step_email, hint = R.string.account_step_email_hint),
    GuideStep(R.string.code_step_return)
)

/**
 * The first page of the setup. A new account opens on Cloudflare's home page, and makes no code
 * before its email is confirmed, so the account is ready before the code is asked for.
 */
@Composable
fun CloudflareAccountScreen(onBack: () -> Unit, onReady: () -> Unit) {
    val context = LocalContext.current
    StartScaffold(title = R.string.account_title, onBack = onBack) {
        StepProgress(page = 1, pages = PAGES_BEFORE_CODE + CODE_PAGES)
        NumberedSteps(AccountSteps)
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.code_open_cloudflare,
            onClick = {
                val signUp = Intent(Intent.ACTION_VIEW, Uri.parse(CLOUDFLARE_SIGN_UP_PAGE))
                context.startActivity(signUp)
            }
        )
        StartSecondButton(label = R.string.account_ready, onClick = onReady)
    }
}
