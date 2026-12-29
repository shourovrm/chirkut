package app.chirkut.ui.chats

class NewChatActions(
    val onBack: () -> Unit,
    val onOpen: (Person) -> Unit,
    val onOpenNotes: () -> Unit,
    val ways: OtherWays
)

/** The ways to start a chat other than picking a person. */
class OtherWays(val onNewGroup: () -> Unit, val onScan: () -> Unit, val onGuestLink: () -> Unit)
