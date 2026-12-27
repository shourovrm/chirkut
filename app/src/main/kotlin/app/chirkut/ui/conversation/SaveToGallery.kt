package app.chirkut.ui.conversation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.chirkut.R
import kotlinx.coroutines.launch

/**
 * Saves the selected photos and videos to the gallery. Android 10 and newer need no
 * permission; older ones are asked for storage first.
 */
@Composable
fun rememberSaveToGallery(state: ConversationState): () -> Unit {
    val context = LocalContext.current
    // The scope of the screen: saving clears the selection, and with it what called this.
    val save = { state.scope.launch { state.saveSelectedToGallery(context) } }
    val askStorage = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) save() else state.notice = R.string.media_save_failed
    }
    return {
        val storage = Manifest.permission.WRITE_EXTERNAL_STORAGE
        val missing = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, storage) != PackageManager.PERMISSION_GRANTED
        if (missing) askStorage.launch(storage) else save()
    }
}
