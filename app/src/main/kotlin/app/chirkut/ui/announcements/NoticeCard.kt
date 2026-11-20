package app.chirkut.ui.announcements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.AvatarColors
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** One notice: who posted it and when, its text, and its event or poll if it has one. */
@Composable
fun NoticeCard(notice: Notice, onChange: (Notice) -> Unit, onReport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        NoticeHeader(notice, onReport)
        Text(notice.title, style = MaterialTheme.typography.titleLarge)
        if (notice.body.isNotBlank()) {
            Text(notice.body, style = MaterialTheme.typography.bodyLarge)
        }
        when (val attachment = notice.attachment) {
            is NoticeEvent -> EventBlock(attachment) { onChange(notice.copy(attachment = it)) }
            is NoticePoll -> PollBlock(attachment) { onChange(notice.copy(attachment = it)) }
            null -> Unit
        }
    }
}

@Composable
private fun NoticeHeader(notice: Notice, onReport: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        PosterAvatar(notice.author)
        Text(
            text = notice.author.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge
        )
        Text(
            text = notice.time,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        NoticeMenu(onReport)
    }
}

// The shared Avatar draws its initials in titleMedium, which does not fit this small.
@Composable
private fun PosterAvatar(author: NoticeAuthor) {
    Box(
        modifier = Modifier
            .size(Sizes.smallAvatar)
            .background(
                color = AvatarColors[author.colorIndex % AvatarColors.size],
                shape = MaterialTheme.shapes.small
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(author.initials, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun NoticeMenu(onReport: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.action_more)
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.notice_report)) },
                onClick = {
                    menuOpen = false
                    confirming = true
                }
            )
        }
    }
    if (confirming) {
        ReportDialog(
            onConfirm = {
                confirming = false
                onReport()
            },
            onDismiss = { confirming = false }
        )
    }
}

@Composable
private fun ReportDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notice_report_title)) },
        text = { Text(stringResource(R.string.notice_report_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.notice_report_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notice_cancel)) }
        }
    )
}
