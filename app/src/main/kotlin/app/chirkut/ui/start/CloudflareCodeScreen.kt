package app.chirkut.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.SetupLink
import app.chirkut.ui.theme.Spacing

private val CodeSteps = listOf(
    R.string.code_step_sign_in,
    R.string.code_step_create,
    R.string.code_step_copy,
    R.string.code_step_paste
)

/** Takes the code made at Cloudflare, then sets the home up with it. */
@Composable
fun CloudflareCodeRoute(onBack: () -> Unit, onReady: (SetupLink) -> Unit) {
    val setup = rememberHomeSetup()
    // Not saveable: the code opens the person's Cloudflare account, so it stays out of saved state.
    var code by remember { mutableStateOf<String?>(null) }
    val pasted = code
    if (pasted == null) {
        CloudflareCodeScreen(onBack = onBack, onContinue = { code = it })
    } else {
        HomeSetupScreen(
            install = { setup.finishWithCode(pasted) },
            onBack = { code = null },
            onReady = onReady
        )
    }
}

/** The steps to make a code at Cloudflare, and the field to paste it in. */
@Composable
fun CloudflareCodeScreen(onBack: () -> Unit, onContinue: (String) -> Unit) {
    val openCloudflare = rememberOpenCloudflare()
    var typed by remember { mutableStateOf("") }
    StartScaffold(title = R.string.code_title, onBack = onBack) {
        // The steps scroll, so the buttons stay in sight on a small screen and above the keyboard.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            NumberedSteps(CodeSteps)
            StartField(typed, onChange = { typed = it }, label = R.string.code_field)
            Text(
                text = stringResource(R.string.code_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StartButton(
            label = R.string.home_continue,
            onClick = { onContinue(typed.trim()) },
            enabled = typed.isNotBlank()
        )
        TextButton(onClick = openCloudflare, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.code_open_cloudflare))
        }
    }
}
