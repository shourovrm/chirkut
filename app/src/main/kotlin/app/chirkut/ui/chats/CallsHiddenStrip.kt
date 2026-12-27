package app.chirkut.ui.chats

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.components.Strip
import app.chirkut.ui.components.StripBar
import app.chirkut.ui.rememberCallReadiness

/** Stays above the chats for as long as this phone hides calls while it is locked. */
@Composable
fun CallsHiddenStrip(onFix: () -> Unit) {
    val readiness = rememberCallReadiness()
    if (!readiness.hiddenWhenLocked) return
    val count = readiness.settingsToChange
    val strip = Strip(
        icon = R.drawable.ic_phone_disabled,
        title = stringResource(R.string.calls_hidden),
        line = pluralStringResource(R.plurals.calls_settings_to_change, count, count)
    )
    StripBar(strip, onFix) {
        Text(stringResource(R.string.calls_fix), style = MaterialTheme.typography.labelLarge)
    }
}
