package app.chirkut.ui.chats

import androidx.compose.runtime.mutableStateListOf
import app.chirkut.sample.ChatSummary
import app.chirkut.sample.Member
import app.chirkut.sample.SampleData
import app.chirkut.ui.conversation.SAMPLE_MEMBER_COUNT
import app.chirkut.ui.conversation.currentTime

private class Group(val chat: ChatSummary, val memberCount: Int)

/** The chats of the Chats tab. Groups made while the app runs live here until chats are stored. */
object ChatList {
    private val groups = mutableStateListOf<Group>()

    val all: List<ChatSummary> get() = groups.map { it.chat } + SampleData.chats

    /** Adds a group of the picked members, and the reader, at the top of the list. */
    fun addGroup(name: String, members: List<Member>) {
        val chat = ChatSummary(
            name = name,
            initials = name.take(1),
            colorIndex = groups.size,
            lastLine = members.joinToString { it.name },
            time = currentTime()
        )
        groups.add(0, Group(chat, members.size + 1))
    }

    /** The chat with this name. A name nobody has a chat with is a new chat with that person. */
    fun named(name: String): ChatSummary {
        all.firstOrNull { it.name == name }?.let { return it }
        val member = SampleData.members.firstOrNull { it.name == name }
        val initials = member?.initials ?: name.take(1)
        return ChatSummary(name, initials, member?.colorIndex ?: 0, lastLine = "", time = "")
    }

    /** How many people are in the chat, or null for a chat with one person. */
    fun memberCount(name: String): Int? {
        groups.firstOrNull { it.chat.name == name }?.let { return it.memberCount }
        val isGroup = SampleData.members.none { it.name == name }
        return if (isGroup) SAMPLE_MEMBER_COUNT else null
    }
}
