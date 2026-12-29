package app.chirkut.ui.start

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Hands over the text that was copied last. */
@Composable
fun PasteButton(onPaste: (String) -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    FilledTonalButton(
        onClick = {
            scope.launch {
                val copied = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text ?: return@launch
                onPaste(copied.toString())
            }
        },
        modifier = Modifier.padding(end = Spacing.dp8),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(stringResource(R.string.join_action_paste))
    }
}

@Composable
fun ClearButton(onClear: () -> Unit) {
    IconButton(onClick = onClear) {
        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.join_action_clear))
    }
}
