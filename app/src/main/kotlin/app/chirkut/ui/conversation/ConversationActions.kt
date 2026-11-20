package app.chirkut.ui.conversation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.chirkut.media.startIfPossible

private const val CLIP_LABEL = "message"

fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, text))
}

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null))
}

/** False when the phone has no app that opens web addresses. */
fun openLink(context: Context, address: String): Boolean =
    startIfPossible(context, Intent(Intent.ACTION_VIEW, Uri.parse(address)))
