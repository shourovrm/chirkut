package app.chirkut.ui.start

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.SetupLink
import app.chirkut.ui.theme.Spacing

/** The page about the account comes before the pages about the code. */
const val PAGES_BEFORE_CODE = 1

/** One page to get the code, and one to paste it. */
const val CODE_PAGES = 2

private val CodeSteps = listOf(
    GuideStep(
        R.string.code_step_summary,
        button = ButtonPicture(R.drawable.cloudflare_button_summary, R.string.code_button_summary)
    ),
    GuideStep(
        R.string.code_step_create,
        button = ButtonPicture(R.drawable.cloudflare_button_create, R.string.code_button_create)
    ),
    GuideStep(R.string.code_step_copy, hint = R.string.code_step_copy_hint)
)

/** Takes the code made at Cloudflare, then sets the home up with it. */
@Composable
fun CloudflareCodeRoute(onBack: () -> Unit, onReady: (SetupLink) -> Unit) {
    val setup = rememberHomeSetup()
    // Not saveable: the code opens the person's Cloudflare account, so it stays out of saved state.
    var code by remember { mutableStateOf<String?>(null) }
    val pasted = code
    if (pasted == null) {
        CloudflareCodeScreen(PAGES_BEFORE_CODE, onBack = onBack, onCode = { code = it })
    } else {
        val work = HomeWork(
            install = { onStage -> setup.finishWithCode(pasted, onStage) },
            turnOnCalls = { origin -> setup.turnOnCallsWithCode(origin, pasted) }
        )
        HomeSetupScreen(work, onBack = { code = null }, onReady = onReady)
    }
}

/** The page to get a code from Cloudflare, then the one to paste it. [pagesBefore] are done. */
@Composable
fun CloudflareCodeScreen(pagesBefore: Int, onBack: () -> Unit, onCode: (String) -> Unit) {
    var copied by rememberSaveable { mutableStateOf(false) }
    val pages = pagesBefore + CODE_PAGES
    if (copied) {
        PasteCodeScreen(onBack = { copied = false }, onCode = onCode) { StepProgress(pages, pages) }
    } else {
        GetCodeScreen(onBack = onBack, onCopied = { copied = true }) {
            StepProgress(pagesBefore + 1, pages)
        }
    }
}

@Composable
private fun GetCodeScreen(
    onBack: () -> Unit,
    onCopied: () -> Unit,
    progress: @Composable () -> Unit
) {
    val openCloudflare = rememberOpenCloudflare()
    StartScaffold(title = R.string.code_get_title, onBack = onBack) {
        progress()
        // The steps scroll, so the buttons stay in sight on a small screen.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            NumberedSteps(CodeSteps)
            HomeNote(R.string.code_other_page)
        }
        StartButton(label = R.string.code_open_cloudflare, onClick = openCloudflare)
        StartSecondButton(label = R.string.code_copied, onClick = onCopied)
    }
}

@Composable
private fun PasteCodeScreen(
    onBack: () -> Unit,
    onCode: (String) -> Unit,
    progress: @Composable () -> Unit
) {
    BackHandler(onBack = onBack)
    var typed by remember { mutableStateOf("") }
    StartScaffold(title = R.string.code_title, onBack = onBack) {
        progress()
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.code_field)) },
            trailingIcon = {
                if (typed.isEmpty()) PasteButton { typed = it } else ClearButton { typed = "" }
            },
            singleLine = true,
            colors = startFieldColors()
        )
        HomeNote(R.string.code_hint)
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.home_continue,
            onClick = { onCode(typed.trim()) },
            enabled = typed.isNotBlank()
        )
    }
}
