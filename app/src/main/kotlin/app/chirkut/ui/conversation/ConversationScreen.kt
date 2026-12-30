package app.chirkut.ui.conversation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.call.CallBar
import app.chirkut.ui.share.PendingShare
import app.chirkut.ui.theme.ChatSkinFrame
import app.chirkut.ui.theme.ChatSkinGround
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** One chat: the messages of the chat, a composer, and the actions on selected messages. */
@Composable
fun ConversationScreen(opened: OpenChat, choices: ChatChoices, actions: ChatBarActions) {
    val scope = rememberCoroutineScope()
    val state = remember(opened.link?.chatId) {
        val sample = if (opened.link == null) sampleMessagesFor(opened.chat.name) else emptyList()
        ConversationState(sample, scope, opened.link)
    }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    // A chat opened from Share to takes the shared item once; a sample chat cannot send it.
    LaunchedEffect(state) {
        if (opened.link != null) PendingShare.take()?.let { state.receiveShared(context, it) }
    }
    MediaEffects(state, snackbar)
    LiveEffects(state)
    BackHandler(enabled = state.selecting, onBack = state::clearSelection)
    ChatSkinFrame(choices.skin) {
        Scaffold(
            topBar = {
                Column {
                    ConversationTopBar(opened, state, actions)
                    CallBar(onReturn = actions.onReturnToCall)
                }
            },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding -> ConversationBody(state, choices, Modifier.padding(padding)) }
    }
    // Outside the frame: dialogs and sheets keep the app's colours.
    ConversationDialogs(state)
}

/** The messages, and the composer under them. */
@Composable
private fun ConversationBody(state: ConversationState, choices: ChatChoices, modifier: Modifier) {
    Column(modifier.fillMaxSize().imePadding()) {
        ChatSkinGround(choices.skin, Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                DisappearNotice(choices.disappearAfter)
                MessageList(state, Modifier.weight(1f))
            }
        }
        if (state.preparingVideo) PreparingVideo()
        val deleted = rememberDeletedCommunity()
        if (deleted == null) Composer(state) else DeletedCommunityLine(deleted)
    }
}

@Composable
private fun ConversationTopBar(
    opened: OpenChat,
    state: ConversationState,
    actions: ChatBarActions
) {
    if (!state.selecting) {
        ChatTopBar(opened, actions)
        return
    }
    SelectionTopBar(
        count = state.selectedIds.size,
        actions = SelectionActions(
            onClose = state::clearSelection,
            onForward = state.forwardAction(),
            onDelete = { state.confirmingDelete = true }
        )
    )
}

@Composable
private fun DisappearNotice(option: DisappearAfter) {
    if (!option.hasTime) return
    val line = stringResource(R.string.conversation_disappear_line, stringResource(option.label))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_timer),
            contentDescription = null,
            modifier = Modifier.size(Sizes.inlineIcon),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = line,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Laid out from the bottom, newest first, so a chat opens at its newest message without
// scrolling while the screen slides in. A new message scrolls into view.
@Composable
private fun MessageList(state: ConversationState, modifier: Modifier) {
    val listState = rememberLazyListState()
    var opened by remember { mutableStateOf(emptySet<String>()) }
    val rows by remember(state) {
        derivedStateOf { chatRows(state.messages, state.calls, opened) }
    }
    LaunchedEffect(rows.lastOrNull()?.key) {
        if (rows.isNotEmpty()) listState.animateScrollToItem(0)
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        reverseLayout = true,
        contentPadding = PaddingValues(vertical = Spacing.dp8),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4, Alignment.Bottom)
    ) {
        items(rows.asReversed(), key = { it.key }) { row ->
            ChatRowItem(row, state) {
                opened = if (row.key in opened) opened - row.key else opened + row.key
            }
        }
    }
}

@Composable
private fun ChatRowItem(row: ChatRow, state: ConversationState, onToggleCalls: () -> Unit) {
    when (row) {
        is DayRow -> DayItem(row)
        is MessageRow -> MessageItem(row.message, state)
        is CallRow -> CallItem(row.call)
        is FoldedCallsRow -> FoldedCallsItem(row, onToggleCalls)
        // Only a real chat has calls.
        is MissedCallsRow -> state.link?.let { MissedCallsItem(row, it) }
    }
}

@Composable
private fun PreparingVideo() {
    Text(
        text = stringResource(R.string.media_preparing_video),
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp8),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
