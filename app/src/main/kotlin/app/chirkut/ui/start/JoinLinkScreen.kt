package app.chirkut.ui.start


import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.R

/** The link field starts with [initialLink], filled when a code was scanned. */
class JoinLinkForm(val initialLink: String = "", val state: FormState = FormState())

/** One field for the invite link. */
@Composable
fun JoinLinkScreen(onBack: () -> Unit, onJoin: (String) -> Unit, form: JoinLinkForm) {
    var link by rememberSaveable { mutableStateOf(form.initialLink) }
    StartScaffold(title = R.string.join_link_title, onBack = onBack) {
        StartField(link, onChange = { link = it }, label = R.string.join_link_title)
        form.state.problem?.let { ProblemLine(it) }
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.join_link_action,
            onClick = { onJoin(link.trim()) },
            enabled = link.isNotBlank() && !form.state.busy
        )
    }
}
