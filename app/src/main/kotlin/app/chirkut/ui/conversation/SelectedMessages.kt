package app.chirkut.ui.conversation

import app.chirkut.messaging.deleteForEveryone
import app.chirkut.ui.share.PendingShare
import app.chirkut.ui.share.SharedItem

private val sentStates = setOf(Delivery.Sent, Delivery.Delivered, Delivery.Read)

/**
 * True when Delete for everyone can do something: every selected message is an own sent one
 * in a real chat, and someone has not seen at least one of them.
 */
val ConversationState.canDeleteForEveryone: Boolean
    get() {
        val selected = messages.filter { it.id in selectedIds }
        val ownSent = selected.all { it.sender == null && it.delivery in sentStates }
        return link != null && ownSent && selected.any { it.delivery != Delivery.Read }
    }

/** Selects a message, or lets go of it. The first one selected opens its list of actions. */
fun ConversationState.longPress(id: String) {
    toggle(id)
    menuFor = id.takeIf { selectedIds == setOf(id) }
}

/** Removes the selected messages from this phone only. */
fun ConversationState.deleteForMe() {
    val ids = selectedIds
    val live = link
    if (live == null) {
        messages.removeAll { it.id in ids }
    } else {
        guarded { for (id in ids) live.service.deleteMessage(id) }
    }
    clearSelection()
}

/** Removes the selected own messages here and from every phone that has not shown them. */
fun ConversationState.deleteForEveryone() {
    val ids = selectedIds.toList()
    val live = link ?: return
    guarded { live.service.deleteForEveryone(live.chatId, ids) }
    clearSelection()
}

/**
 * Hands the selected messages, in chat order, to Forward to, which opens by itself. Null in
 * a sample chat, which has nothing to forward.
 */
fun ConversationState.forwardAction(): (() -> Unit)? {
    if (link == null) return null
    return {
        PendingShare.item =
            SharedItem.Forward(messages.filter { it.id in selectedIds }.map { it.id })
        clearSelection()
    }
}

/** The selected message when it is a single own message of a real chat, for Info. */
fun ConversationState.selectedOwnMessage(): String? {
    val selected = messages.filter { it.id in selectedIds }
    val only = selected.singleOrNull() ?: return null
    return only.id.takeIf { link != null && only.sender == null && only.delivery in sentStates }
}
