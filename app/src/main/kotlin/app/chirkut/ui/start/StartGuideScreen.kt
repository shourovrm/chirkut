package app.chirkut.ui.start

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** What a community needs before it can start, for a person without a home for it. */
@Composable
fun StartGuideScreen(@StringRes title: Int, actions: StartGuideActions) {
    StartScaffold(title = title, onBack = actions.onBack) {
        Text(stringResource(R.string.start_lead), style = MaterialTheme.typography.bodyLarge)
        Need(R.drawable.ic_mail, R.string.start_need_email)
        Need(R.drawable.ic_language, R.string.start_need_browser)
        Spacer(Modifier.weight(1f))
        StartButton(label = R.string.start_action_begin, onClick = actions.onBegin)
        // A phone that did not set its home up has nothing saved to ask from.
        TextButton(onClick = actions.onUseHome, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.start_action_use_home))
        }
    }
}

/** What the buttons of the first page do. */
class StartGuideActions(val onBack: () -> Unit, val onBegin: () -> Unit, val onUseHome: () -> Unit)

@Composable
private fun Need(@DrawableRes icon: Int, @StringRes text: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
    }
}
