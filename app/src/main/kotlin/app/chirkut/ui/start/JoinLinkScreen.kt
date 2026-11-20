package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.R

/** One field for the invite link. */
@Composable
fun JoinLinkScreen(onBack: () -> Unit, onJoin: (String) -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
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
