package app.chirkut.ui.start

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.chirkut.R

private val Lines = listOf(
    R.string.how_line_community,
    R.string.how_line_home,
    R.string.how_line_admin,
    R.string.how_line_private
)

/** What a community is and where it runs, in a few short lines. */
@Composable
fun HowItWorksScreen(onBack: () -> Unit) {
    StartScaffold(title = R.string.start_action_how_it_works, onBack = onBack) {
        for (line in Lines) {
            Text(text = stringResource(line), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
