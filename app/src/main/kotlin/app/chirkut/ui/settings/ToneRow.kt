package app.chirkut.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.IntentCompat
import app.chirkut.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "ToneRow"

/**
 * A tone of the phone: its [address], which is empty for the phone's own, and its [type], one
 * of the RingtoneManager constants.
 */
class Tone(val address: String, val type: Int, val onPick: (String) -> Unit)

/** A row that names the chosen tone and opens the phone's list of tones. */
@Composable
fun ToneRow(@StringRes label: Int, tone: Tone) {
    val context = LocalContext.current
    val phoneTone = RingtoneManager.getDefaultUri(tone.type)
    val picker = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        val data = result.data ?: return@rememberLauncherForActivityResult
        val picked = IntentCompat.getParcelableExtra(
            data,
            RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
            Uri::class.java
        )
        val isPhoneTone = picked == null || picked == phoneTone
        tone.onPick(if (isPhoneTone) "" else picked.toString())
    }
    ValueRow(label, toneName(tone.address), onClick = {
        try {
            picker.launch(toneList(tone, phoneTone))
        } catch (missing: ActivityNotFoundException) {
            Log.w(TAG, "this phone has no list of tones", missing)
            Toast.makeText(context, R.string.media_no_app, Toast.LENGTH_SHORT).show()
        }
    })
}

private fun toneList(tone: Tone, phoneTone: Uri?): Intent {
    val current = if (tone.address.isEmpty()) phoneTone else Uri.parse(tone.address)
    return Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, tone.type)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, phoneTone)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
}

@Composable
private fun toneName(address: String): String {
    val context = LocalContext.current
    val phoneTone = stringResource(R.string.settings_choice_default)
    val name by produceState(initialValue = "", address, phoneTone) {
        value = if (address.isEmpty()) phoneTone else titleOf(context, address)
    }
    return name
}

private suspend fun titleOf(context: Context, address: String): String =
    withContext(Dispatchers.IO) {
        RingtoneManager.getRingtone(context, Uri.parse(address))?.getTitle(context).orEmpty()
    }
