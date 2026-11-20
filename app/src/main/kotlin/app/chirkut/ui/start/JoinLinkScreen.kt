package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.R

/** One field for the invite link, filled with [initialLink] when a code was scanned. */
@Composable
fun JoinLinkScreen(onBack: () -> Unit, onJoin: (String) -> Unit, initialLink: String = "") {
    var link by rememberSaveable { mutableStateOf(initialLink) }
    StartScaffold(title = R.string.join_link_title, onBack = onBack) {
        StartField(link, onChange = { link = it }, label = R.string.join_link_title)
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.join_link_action,
            onClick = { onJoin(link.trim()) },
            enabled = link.isNotBlank()
        )
    }
}
