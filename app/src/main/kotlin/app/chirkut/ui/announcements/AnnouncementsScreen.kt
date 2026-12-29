package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.chats.RefreshWhileShown
import app.chirkut.ui.theme.Spacing

// Keeps the last notice clear of the floating button.
private val ButtonClearance = Spacing.dp64 + Spacing.dp16

/** The notices of the community, newest first. Only an admin gets the New notice button. */
@Composable
fun AnnouncementsScreen(isAdmin: Boolean, onBack: () -> Unit, onNewNotice: () -> Unit) {
    val service = remember { ChatServices.current }
    RefreshWhileShown(service)
    val actions = rememberNoticeActions(service)
    val entries = rememberNoticeEntries(service)
    MarkRead(service, entries)
    Scaffold(
        topBar = { AnnouncementsTopBar(onBack) },
        floatingActionButton = { if (isAdmin) NewNoticeButton(onNewNotice) }
    ) { padding ->
        if (entries.isEmpty()) {
            NoNotices(Modifier.padding(padding))
        } else {
            NoticeList(entries, actions, Modifier.padding(padding))
        }
    }
}

// Notices that are on screen count as read.
@Composable
private fun MarkRead(service: ChatService?, entries: List<NoticeEntry>) {
    val chatId = entries.firstOrNull()?.chatId
    LaunchedEffect(entries.size) {
        if (service != null && chatId != null) service.markSeen(chatId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnouncementsTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.announcements)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back)
                )
            }
        }
    )
}

@Composable
private fun NewNoticeButton(onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_edit),
            contentDescription = stringResource(R.string.notice_new)
        )
    }
}

@Composable
private fun NoNotices(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.CenterVertically)
    ) {
        Icon(painterResource(R.drawable.ic_campaign), contentDescription = null, tint = color)
        Text(stringResource(R.string.notice_none), color = color)
    }
}

@Composable
private fun NoticeList(entries: List<NoticeEntry>, actions: NoticeActions, modifier: Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = ButtonClearance)) {
        itemsIndexed(entries) { index, entry ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NoticeCard(entry.notice, onChange = { actions.change(entry, it) })
        }
    }
}

@Composable
internal fun rememberNoticeActions(service: ChatService?): NoticeActions {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember { NoticeActions(service, scope, context) }
}
