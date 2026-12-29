package app.chirkut.ui.start

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_CLIENT_ID
import app.chirkut.community.HomeSetup
import app.chirkut.community.NewHome
import app.chirkut.community.SetupLink
import app.chirkut.community.SetupStage
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun rememberHomeSetup(): HomeSetup {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    return remember { HomeSetup(app) }
}

/** Opens the page of Cloudflare where setting up a home begins. */
@Composable
fun rememberOpenCloudflare(): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val setup = rememberHomeSetup()
    return {
        scope.launch {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(setup.begin())))
        }
    }
}

/**
 * What sets a home up with the access the person gave. [turnOnCalls] takes the address of the
 * home. It is null when the access was given back after [install].
 */
class HomeWork(
    val install: suspend (onStage: (SetupStage) -> Unit) -> NewHome,
    val turnOnCalls: (suspend (origin: String) -> Boolean)?
)

/** Sets the home up, offers to turn on calls, and shows the owner code. */
@Composable
fun HomeSetupScreen(work: HomeWork, onBack: () -> Unit, onReady: (SetupLink) -> Unit) {
    BackHandler(onBack = onBack)
    var home by remember { mutableStateOf<NewHome?>(null) }
    var hasCalls by remember { mutableStateOf<Boolean?>(null) }
    val ready = home
    val turnOnCalls = work.turnOnCalls
    if (ready == null) {
        InstallScreen(work.install, onBack) { installed ->
            home = installed
            if (installed.hasCallRelay || turnOnCalls == null) hasCalls = installed.hasCallRelay
        }
        return
    }
    val calls = hasCalls
    if (calls == null && turnOnCalls != null) {
        TurnOnCallsScreen({ turnOnCalls(ready.setup.origin) }, onBack) { hasCalls = it }
        return
    }
    StartScaffold(title = R.string.home_owner_code_title, onBack = onBack) {
        HomeNote(R.string.home_owner_code_hint)
        OwnerCode(ready.ownerCode)
        if (calls == false) HomeNote(R.string.home_no_call_relay)
        // The app gives back the access of a sign-in, but it cannot delete a pasted code.
        if (CLOUDFLARE_CLIENT_ID.isEmpty()) HomeNote(R.string.home_delete_code)
        Spacer(Modifier.weight(1f))
        OwnerCodeButtons(ready.ownerCode, onSaved = { onReady(ready.setup) })
    }
}

@Composable
fun HomeNote(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun OwnerCode(code: String) {
    Text(
        text = code,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerLowest,
                MaterialTheme.shapes.medium
            )
            .padding(Spacing.dp16),
        style = MaterialTheme.typography.titleMedium
    )
}

// The phone keeps the code, but the person is the second keeper: a new phone starts without it.
@Composable
private fun OwnerCodeButtons(code: String, onSaved: () -> Unit) {
    val copyOwnerCode = rememberCopyOwnerCode()
    StartSecondButton(label = R.string.home_copy_code, onClick = { copyOwnerCode(code) })
    StartButton(label = R.string.home_owner_code_saved, onClick = onSaved)
}
