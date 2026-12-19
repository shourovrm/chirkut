package app.chirkut.ui.share

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat

/**
 * What waits for a chat to be picked: what another app shared into Chirkut (a text or link,
 * or one photo, video or file), or messages forwarded from a chat.
 */
sealed interface SharedItem {
    class Text(val text: String) : SharedItem

    /** [type] is the MIME type the sharing app gave, such as image/jpeg. */
    class Media(val uri: Uri, val type: String) : SharedItem

    /** Messages of a chat to forward, by id. */
    class Forward(val messageIds: List<String>) : SharedItem
}

/** The shared item waiting for the person to pick a chat, then for that chat to take it. */
object PendingShare {
    var item by mutableStateOf<SharedItem?>(null)

    /** Hands the item to the chat that takes it, once. */
    fun take(): SharedItem? = item.also { item = null }
}

/**
 * The item of a share intent from another app, or null for any other intent. A file is taken
 * only from another app's content provider: a file:// link or one of [ownFiles] could make this
 * app send its own private files.
 */
fun sharedItemOf(intent: Intent?, ownFiles: String): SharedItem? {
    if (intent?.action != Intent.ACTION_SEND) return null
    val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        ?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT && it.authority != ownFiles }
    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
    return when {
        stream != null -> SharedItem.Media(stream, intent.type.orEmpty())
        text != null -> SharedItem.Text(text)
        else -> null
    }
}
