package app.chirkut.ui.chats

class NewChatActions(
    val onBack: () -> Unit,
    val onOpen: (Person) -> Unit,
    val onNewGroup: () -> Unit,
    val onMessageYourself: () -> Unit,
    val codes: CodeActions
)

/** The contact codes: scan someone's, or show one's own. */
class CodeActions(
    val onScan: () -> Unit,
    val onShowOwn: () -> Unit,
    val onGuestLink: () -> Unit
)
