package app.chirkut.ui.people

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.messaging.ChatServices
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.calls.CallArrow
import app.chirkut.ui.calls.direction
import app.chirkut.ui.calls.formatCallTime
import app.chirkut.ui.calls.resultText
import app.chirkut.ui.chats.Person
import app.chirkut.ui.chats.rememberStarter
import app.chirkut.ui.components.ActionTiles
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.PageAction
import app.chirkut.ui.components.PageHeader
import app.chirkut.ui.components.PagePhoto
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.components.rememberPhoto
import app.chirkut.ui.conversation.ChatSettingRows
import app.chirkut.ui.conversation.rememberChatWith
import app.chirkut.ui.goBack
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.Sizes
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** The page of one person: how to reach them, what is set for them, and the calls with them. */
@Composable
fun PersonScreen(memberKey: String, navController: NavHostController) {
    val roster = rememberRoster()
    val chat = rememberChatWith(memberKey)
    val history = rememberCommunityService().database.callHistory()
    val calls by remember(memberKey) { history.observeWith(memberKey) }
        .collectAsState(initial = emptyList())
    val lastName = chat?.title ?: calls.firstOrNull()?.who?.name.orEmpty()
    val person = rememberKnownPerson(memberKey, roster, lastName)
    val back: () -> Unit = { navController.goBack() }
    Scaffold(
        topBar = {
            BackTopBar(back) {
                PersonMenu(person, roster, onGone = { navController.popBackStack() })
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            item {
                PageHeader(person.member.name, person.about) {
                    val photo = rememberPhoto(person.member.photo, ChatServices.current?.vault)
                    PagePhoto(photo) { MemberAvatar(person.member, Sizes.largeAvatar) }
                }
            }
            item { PersonTiles(person, navController) }
            if (chat != null) item { ChatSettingRows(chat, navController) }
            person.rosterId?.let { id -> item { CommunityRows(id, roster, navController) } }
            if (calls.isNotEmpty()) item { SectionHeader(stringResource(R.string.tab_calls)) }
            items(calls, key = { it.id }) { PersonCallRow(it) }
        }
    }
}

@Composable
private fun PersonTiles(person: KnownPerson, navController: NavHostController) {
    val contact = person.contact ?: return
    val starter = rememberStarter(navController)
    val call = rememberPersonCall(person.member.key)
    ActionTiles(
        listOf(
            PageAction(R.string.people_message, R.drawable.ic_chat) {
                starter.openPerson(Person(person.member, contact))
            },
            PageAction(R.string.action_call, R.drawable.ic_call) { call(false) },
            PageAction(R.string.people_video, R.drawable.ic_videocam) { call(true) }
        )
    )
}

/** What is possible with a member of the community only. */
@Composable
private fun CommunityRows(id: Int, roster: Roster, navController: NavHostController) {
    val member = roster.member(id)
    val verifiedOn = roster.verifiedOn(id)
    val verify = if (verifiedOn == null) R.string.people_verify else R.string.verified
    PageRow(
        RowLabel(verify, R.drawable.ic_verified_user),
        onClick = { navController.navigate(securityCodeRoute(member.key)) },
        end = verifiedOn?.let { { RowValue(it) } }
    )
    if (id in roster.blocked) {
        PageRow(RowLabel(R.string.phone_unblock, R.drawable.ic_block), { roster.unblock(id) })
    } else {
        BlockRow(member.name) { roster.apply(MemberChange.Block, id) }
    }
}

@Composable
private fun BlockRow(name: String, onBlock: () -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val change = MemberChange.Block
    PageRow(RowLabel(change.label, change.icon, loss = true), onClick = { asking = true })
    if (asking) {
        ChangeDialog(change, name) { confirmed ->
            asking = false
            if (confirmed) onBlock()
        }
    }
}

@Composable
private fun PersonCallRow(call: CallHistoryEntry) {
    val kind = if (call.kind.video) R.string.call_video else R.string.call_voice_short
    val started = Instant.ofEpochMilli(call.timing.startedAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    val yesterday = stringResource(R.string.calls_yesterday)
    ListItem(
        headlineContent = { Text(call.resultText(LocalContext.current, kind)) },
        leadingContent = { CallArrow(call.direction()) },
        trailingContent = { RowValue(formatCallTime(started, LocalDateTime.now(), yesterday)) }
    )
}
