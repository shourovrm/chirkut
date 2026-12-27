package app.chirkut.ui.calls

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.startPerson
import app.chirkut.sample.CallRecord
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.failureLabel
import app.chirkut.ui.call.rememberCallPermissions
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import java.time.LocalDateTime
import kotlinx.coroutines.launch

/**
 * The calls with one person, newest first, and the ways to reach them. [memberKey] is hex.
 * Message and the call buttons are hidden once the person is no longer a member.
 */
@Composable
fun CallInfoScreen(memberKey: String, onBack: () -> Unit, onOpenChat: (chatId: String) -> Unit) {
    val history = rememberCommunityService().database.callHistory()
    val entries by remember(memberKey) { history.observeWith(memberKey) }
        .collectAsState(initial = emptyList())
    val isMember by produceState(initialValue = false, memberKey) {
        value = ChatServices.current?.members?.contact(memberKey.hexToByteArray()) != null
    }
    Scaffold(topBar = { BackTopBar(onBack, stringResource(R.string.call_info_title)) }) { padding ->
        Column(Modifier.padding(padding)) {
            val latest = entries.firstOrNull()
            if (latest != null) {
                val person = latest.toRecord(
                    LocalDateTime.now(),
                    stringResource(R.string.calls_yesterday)
                )
                CallInfoHeader(person)
                // Someone who left the community can no longer be written to or called.
                if (isMember) ReachActions(memberKey, onOpenChat)
            }
            CallList(entries)
        }
    }
}

private suspend fun chatWith(memberKey: String): String {
    val chats = checkNotNull(ChatServices.current) { "no chat service" }
    val contact = checkNotNull(chats.members.contact(memberKey.hexToByteArray())) {
        "this member cannot be written to yet"
    }
    return chats.startPerson(contact)
}

@Composable
private fun CallInfoHeader(person: CallRecord) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersonAvatar(person.memberKey, Sizes.largeAvatar) {
            Avatar(person.initials, person.colorIndex, Sizes.largeAvatar)
        }
        Spacer(Modifier.height(Spacing.dp16))
        Text(person.name, style = MaterialTheme.typography.headlineMedium)
    }
}

// Message, voice call and video call, as on the member's profile.
@Composable
private fun ReachActions(memberKey: String, onOpenChat: (chatId: String) -> Unit) {
    val center = LocalCallCenter.current ?: return
    val scope = rememberCoroutineScope()
    var video by remember { mutableStateOf(false) }
    val askPermissions = rememberCallPermissions { granted ->
        if (granted.microphone) {
            center.startCall(listOf(memberKey.hexToByteArray()), video && granted.camera)
        }
    }
    val onMessage = { scope.launch { onOpenChat(chatWith(memberKey)) } }
    val onCall = { wantVideo: Boolean ->
        video = wantVideo
        askPermissions(wantVideo)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.dp16),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp24, Alignment.CenterHorizontally)
    ) {
        InfoAction(R.drawable.ic_chat, R.string.people_message) { onMessage() }
        InfoAction(R.drawable.ic_call, R.string.call_voice) { onCall(false) }
        InfoAction(R.drawable.ic_videocam, R.string.action_video_call) { onCall(true) }
    }
}

@Composable
private fun InfoAction(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(Spacing.dp56),
            shape = MaterialTheme.shapes.medium,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(painter = painterResource(icon), contentDescription = null)
        }
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CallList(entries: List<CallHistoryEntry>) {
    val now = LocalDateTime.now()
    val yesterday = stringResource(R.string.calls_yesterday)
    LazyColumn {
        items(entries, key = { it.id }) { entry ->
            val record = entry.toRecord(now, yesterday)
            ListItem(
                headlineContent = { Text(stringResource(kindLabel(record))) },
                supportingContent = { DirectionAndTime(record) },
                leadingContent = {
                    Icon(painter = painterResource(kindIcon(record)), contentDescription = null)
                },
                trailingContent = { Text(lengthOf(entry)) }
            )
        }
    }
}

@StringRes
internal fun kindLabel(call: CallRecord) =
    if (call.video) R.string.action_video_call else R.string.call_voice

@DrawableRes
private fun kindIcon(call: CallRecord) =
    if (call.video) R.drawable.ic_videocam else R.drawable.ic_call

@Composable
internal fun lengthOf(entry: CallHistoryEntry): String = when {
    entry.timing.missed -> stringResource(R.string.call_info_missed)
    entry.failure != null -> stringResource(failureLabel(entry.failure))
    // Answered without the phones reaching each other, or a call from an older version.
    entry.timing.durationSeconds == 0L -> stringResource(R.string.call_info_not_connected)
    else -> formatCallLength(entry.timing.durationSeconds)
}
