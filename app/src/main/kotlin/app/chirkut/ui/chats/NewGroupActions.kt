package app.chirkut.ui.chats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class NewGroupActions(val onBack: () -> Unit, val onCreate: (String, List<Person>) -> Unit)
