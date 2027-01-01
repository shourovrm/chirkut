package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.leaveGroup
import app.chirkut.messaging.renameGroup
import app.chirkut.sample.Member
import app.chirkut.storage.ChatListRow
import app.chirkut.ui.Tab
import app.chirkut.ui.chats.MemberRow
import app.chirkut.ui.chats.toMember
import app.chirkut.ui.components.ActionTiles
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.LeaveDialog
import app.chirkut.ui.components.NameDialog
import app.chirkut.ui.components.PageAction
import app.chirkut.ui.components.PageHeader
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.goBack
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.people.personRoute
import app.chirkut.ui.profile.OwnAvatar
import app.chirkut.ui.theme.Sizes
import kotlinx.coroutines.launch

// Long enough for any name; a longer one does not fit the lists.
private const val NAME_MAX_CHARS = 100

/** The page of a group: calling it, what is set for it, who is in it, and leaving. */
@Composable
fun GroupScreen(chatId: String, navController: NavHostController) {
    val service = ChatServices.current ?: return
    val chat = rememberChatRow(chatId) ?: return
    val members = rememberGroupMembers(service, chatId)
    val deleted = rememberDeletedCommunity()
    val back: () -> Unit = { navController.goBack() }
    // This member is in the group too.
    val count = members.size + 1
    Scaffold(topBar = { BackTopBar(back) { RenameButton(chat, service) } }) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            item {
                PageHeader(chat.title, line = "") {
                    Avatar(chat.title.take(1).uppercase(), colorIndexOf(chat.id), Sizes.largeAvatar)
                }
            }
            if (deleted == null) {
                item { GroupTiles(ChatLink(service, chatId, rememberSettings()), navController) }
            }
            item { ChatSettingRows(chat, navController) }
            item {
                SectionHeader(pluralStringResource(R.plurals.conversation_members, count, count))
            }
            item { YouRow() }
            items(members, key = { it.key }) { member ->
                MemberRow(member, onClick = { navController.navigate(personRoute(member.key)) })
            }
            item { LeaveRow(chat, service) { navController.popBackStack(Tab.Chats.route, false) } }
        }
    }
}

/** The others in the group, by name. Someone who left the community is not listed. */
@Composable
private fun rememberGroupMembers(service: ChatService, chatId: String): List<Member> {
    val keys by remember(chatId) { service.storage.chats.observeMembers(chatId) }
        .collectAsState(initial = emptyList())
    val members by produceState(emptyList<Member>(), keys) {
        value = (keys - service.ownKey)
            .mapNotNull { service.members.contact(it.hexToByteArray())?.toMember() }
            .sortedBy { it.name.lowercase() }
    }
    return members
}

@Composable
private fun GroupTiles(link: ChatLink, navController: NavHostController) {
    val call = rememberChatCall(link)
    ActionTiles(
        listOf(
            PageAction(R.string.action_call, R.drawable.ic_call) { call(false) },
            PageAction(R.string.people_video, R.drawable.ic_videocam) { call(true) },
            PageAction(R.string.call_add, R.drawable.ic_person_add) {
                navController.navigate(addPeopleRoute(link.chatId))
            }
        )
    )
}

@Composable
private fun YouRow() {
    ListItem(
        headlineContent = { RowName(stringResource(R.string.chat_self)) },
        leadingContent = { OwnAvatar(Sizes.avatar) }
    )
}

@Composable
private fun RenameButton(chat: ChatListRow, service: ChatService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var renaming by rememberSaveable { mutableStateOf(false) }
    BarIconButton(R.drawable.ic_edit, R.string.people_edit_name) { renaming = true }
    if (!renaming) return
    NameDialog(chat.title, hint = null) { name ->
        renaming = false
        if (name.isNullOrEmpty() || name == chat.title) return@NameDialog
        scope.launch {
            changeForOthers(context, R.string.phone_error_failed) {
                service.renameGroup(chat.id, name.take(NAME_MAX_CHARS))
            }
        }
    }
}

@Composable
private fun LeaveRow(chat: ChatListRow, service: ChatService, onLeft: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by rememberSaveable { mutableStateOf(false) }
    PageRow(
        RowLabel(R.string.group_leave, R.drawable.ic_logout, loss = true),
        onClick = { asking = true }
    )
    if (!asking) return
    LeaveDialog(chat.title, R.string.group_leave_effect) { confirmed ->
        asking = false
        if (!confirmed) return@LeaveDialog
        scope.launch {
            val left = changeForOthers(context, R.string.phone_error_failed) {
                service.leaveGroup(chat.id)
            }
            if (left) onLeft()
        }
    }
}
