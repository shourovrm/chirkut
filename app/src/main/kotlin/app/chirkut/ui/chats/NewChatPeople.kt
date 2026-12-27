package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.start.rememberCommunity

/** Whom a chat can be started with: the community's members, and people of other communities. */
class NewChatPeople(
    val communityName: String,
    val members: List<Person>,
    val outsiders: List<Person>
)

@Composable
fun rememberNewChatPeople(): NewChatPeople {
    val community by rememberCommunity()
    return NewChatPeople(
        communityName = community?.name.orEmpty(),
        members = rememberPeople(ChatServices.current),
        outsiders = rememberOutsiders(ChatServices.current)
    )
}
