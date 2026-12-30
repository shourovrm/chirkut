package app.chirkut.ui.chats

/** Where a row of the Chats tab leads, and the rows picked. onOpenChat gets the chat's name. */
data class ChatsActions(
    val onOpenChat: (String) -> Unit,
    val onOpenAnnouncements: () -> Unit,
    val onFixCalls: () -> Unit,
    val onOpenRoute: (String) -> Unit,
    val selection: ChatSelection
)
