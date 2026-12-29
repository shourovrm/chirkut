package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.conversation.PhotoDraft
import app.chirkut.ui.profile.rememberOwnName
import app.chirkut.ui.theme.Spacing
import java.io.File

/** Writes one notice. Post is enabled once there is a title. */
@Composable
fun NewNoticeScreen(
    onClose: () -> Unit,
    onPost: (Notice, photos: List<File>) -> Unit,
    posting: Boolean
) {
    var draft by rememberSaveable { mutableStateOf(NoticeDraft()) }
    val author = rememberOwnName()
    val pickPhotos = rememberPhotoPicker { draft = draft.withPhotos(it) }
    Scaffold(
        topBar = {
            NewNoticeTopBar(
                canPost = draft.canPost && author.isNotEmpty() && !posting,
                onClose = onClose,
                onPost = { onPost(draft.toNotice(author, currentTime()), draft.photos) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            NoticeField(
                value = draft.title,
                onChange = { draft = draft.copy(title = it) },
                label = stringResource(R.string.notice_field_title)
            )
            DetailsField(draft.details) { draft = draft.copy(details = it) }
            ChipRow(onEditor = { draft = draft.toggleEditor(it) }, pickPhotos)
            for (photo in draft.photos) {
                PhotoDraft(photo, onRemove = { draft = draft.copy(photos = draft.photos - photo) })
            }
            NoticeEditorArea(draft) { draft = it }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewNoticeTopBar(canPost: Boolean, onClose: () -> Unit, onPost: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.notice_new)) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.notice_close)
                )
            }
        },
        actions = {
            Button(
                onClick = onPost,
                enabled = canPost,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.notice_post))
            }
            Spacer(Modifier.width(Spacing.dp8))
        }
    )
}

@Composable
private fun ChipRow(onEditor: (NoticeEditor) -> Unit, onPhoto: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        NoticeChip(R.string.notice_add_poll, R.drawable.ic_ballot) { onEditor(NoticeEditor.Poll) }
        NoticeChip(R.string.notice_add_event, R.drawable.ic_event) { onEditor(NoticeEditor.Event) }
        NoticeChip(R.string.notice_add_photo, R.drawable.ic_image, onPhoto)
    }
}

@Composable
private fun NoticeChip(label: Int, icon: Int, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(label)) },
        leadingIcon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize)
            )
        },
        shape = MaterialTheme.shapes.small
    )
}

@Composable
private fun NoticeEditorArea(draft: NoticeDraft, onChange: (NoticeDraft) -> Unit) {
    when (draft.editor) {
        NoticeEditor.Poll -> PollEditor(draft.poll) { onChange(draft.copy(poll = it)) }
        NoticeEditor.Event -> EventEditor(draft.event) { onChange(draft.copy(event = it)) }
        null -> Unit
    }
}
