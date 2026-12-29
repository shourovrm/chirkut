package app.chirkut.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.InviteLink
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/** The two ways to join: a field for the invite link, and the camera for its code. */
@Composable
fun JoinLinkScreen(form: JoinForm, onScan: () -> Unit, onBack: () -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    StartScaffold(title = R.string.action_join_community, onBack = onBack) {
        OutlinedTextField(
            value = link,
            onValueChange = { link = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.join_link_title)) },
            trailingIcon = {
                if (link.isEmpty()) PasteButton { link = it } else ClearButton { link = "" }
            },
            singleLine = true,
            colors = startFieldColors()
        )
        form.state.problem?.let { ProblemLine(it) }
        StartButton(
            label = R.string.join_link_action,
            onClick = { form.onJoin(link.trim()) },
            enabled = link.isNotBlank() && !form.state.busy
        )
        OrLine()
        OutlinedButton(
            onClick = onScan,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(painterResource(R.drawable.ic_qr_code_scanner), contentDescription = null)
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.join_action_scan))
        }
    }
}

// Messengers copy a message as a whole, so the link is looked for in the copied text.
@Composable
private fun PasteButton(onPaste: (String) -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    FilledTonalButton(
        onClick = {
            scope.launch {
                val copied = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text ?: return@launch
                onPaste(InviteLink.findIn(copied.toString()) ?: copied.toString())
            }
        },
        modifier = Modifier.padding(end = Spacing.dp8),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(stringResource(R.string.join_action_paste))
    }
}

@Composable
private fun ClearButton(onClear: () -> Unit) {
    IconButton(onClick = onClear) {
        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.join_action_clear))
    }
}

@Composable
private fun OrLine() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        HorizontalDivider(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.join_or),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(Modifier.weight(1f))
    }
}
