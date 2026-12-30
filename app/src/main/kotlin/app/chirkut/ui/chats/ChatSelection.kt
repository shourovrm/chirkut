package app.chirkut.ui.chats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The chats picked in the list, by the id that opens them. */
class ChatSelection {
    var ids by mutableStateOf(emptySet<String>())
        private set

    val active: Boolean get() = ids.isNotEmpty()

    fun toggle(id: String) {
        ids = if (id in ids) ids - id else ids + id
    }

    fun remove(gone: Collection<String>) {
        ids = ids - gone.toSet()
    }

    fun clear() {
        ids = emptySet()
    }
}
