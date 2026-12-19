package app.chirkut.ui.start

import android.content.ClipData
import android.content.ClipDescription
import android.os.PersistableBundle
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.community.HomeSetup
import app.chirkut.community.NewHome
import app.chirkut.community.Problem
import app.chirkut.community.SetupLink
import app.chirkut.community.SignInAnswer
import kotlinx.coroutines.launch

@Composable
fun rememberHomeSetup(): HomeSetup {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    return remember { HomeSetup(app) }
}

/** Installs the community's home, shows its owner code, then goes on to name the community. */
@Composable
fun HomeSetupScreen(answer: SignInAnswer, onBack: () -> Unit, onReady: (SetupLink) -> Unit) {
    val setup = rememberHomeSetup()
    var home by remember { mutableStateOf<NewHome?>(null) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    LaunchedEffect(Unit) {
        problem = attempt { home = setup.finish(answer) }
    }
    StartScaffold(title = R.string.home_title, onBack = onBack) {
        val ready = home
        val failed = problem
        when {
            ready != null -> OwnerCode(ready, onReady)
            failed != null -> ProblemLine(failed)
            else -> Working()
        }
    }
}

@Composable
private fun Working() {
    LinearProgressIndicator(Modifier.fillMaxWidth())
    Text(stringResource(R.string.home_working), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun ColumnScope.OwnerCode(home: NewHome, onReady: (SetupLink) -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Text(stringResource(R.string.home_owner_code), style = MaterialTheme.typography.titleMedium)
    Text(home.ownerCode, style = MaterialTheme.typography.bodyLarge)
    Text(
        text = stringResource(R.string.home_owner_code_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.weight(1f))
    StartButton(label = R.string.home_continue, onClick = { onReady(home.setup) })
    TextButton(
        onClick = {
            val code = ClipData.newPlainText(null, home.ownerCode)
            // Keeps the code out of the clipboard preview and of clipboard sync.
            code.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
            scope.launch { clipboard.setClipEntry(ClipEntry(code)) }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.home_copy_code))
    }
}
