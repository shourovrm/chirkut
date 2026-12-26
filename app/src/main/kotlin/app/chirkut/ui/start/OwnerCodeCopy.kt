package app.chirkut.ui.start

import android.content.ClipData
import android.content.ClipDescription
import android.os.PersistableBundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import kotlinx.coroutines.launch

/** Returns the action that copies an owner code. */
@Composable
fun rememberCopyOwnerCode(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    return { ownerCode ->
        val code = ClipData.newPlainText(null, ownerCode)
        // Keeps the code out of the clipboard preview and of clipboard sync.
        code.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
        scope.launch { clipboard.setClipEntry(ClipEntry(code)) }
    }
}
