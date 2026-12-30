package app.chirkut.ui.start

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.Problem
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Whether a form is waiting for the community and why the last try did not work. */
class FormState(val problem: Problem? = null, val busy: Boolean = false)

/** Runs [action] and returns why it did not work, or null when it did. */
internal suspend fun attempt(action: suspend () -> Unit): Problem? = try {
    action()
    null
} catch (failed: CommunityException) {
    failed.problem
}

/** Runs what a button asks for and says in a toast why it did not work. */
@Composable
fun rememberToasting(): (suspend () -> Unit) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return { action ->
        scope.launch {
            attempt(action)?.let { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
        }
    }
}

/** A line under a form that says what failed. The icon carries the colour, not the text. */
@Composable
fun ProblemLine(problem: Problem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error
        )
        Text(stringResource(problem.message), style = MaterialTheme.typography.bodyMedium)
    }
}
