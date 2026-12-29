package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** One notice: its text, photos, and event or poll, then who posted it and when. */
@Composable
fun NoticeCard(notice: Notice, onChange: (Notice) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Text(notice.title, style = MaterialTheme.typography.titleLarge)
        if (notice.body.isNotBlank()) {
            Text(notice.body, style = MaterialTheme.typography.bodyLarge)
        }
        for (photo in notice.photos) NoticePhoto(photo)
        when (val attachment = notice.attachment) {
            is NoticeEvent -> EventBlock(attachment) { onChange(notice.copy(attachment = it)) }
            is NoticePoll -> PollBlock(attachment) { onChange(notice.copy(attachment = it)) }
            null -> Unit
        }
        Text(
            text = stringResource(R.string.call_tile_label, notice.author, notice.time),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
