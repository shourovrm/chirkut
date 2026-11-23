package app.chirkut.ui.chats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class NewChatActions(
    val onBack: () -> Unit,
    val onOpen: (Person) -> Unit,
    val onNewGroup: () -> Unit,
    val onMessageYourself: () -> Unit
)
