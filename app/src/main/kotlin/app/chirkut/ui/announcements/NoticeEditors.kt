package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** A question and two to six options. */
@Composable
fun PollEditor(poll: PollDraft, onChange: (PollDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        NoticeField(
            value = poll.question,
            onChange = { onChange(poll.copy(question = it)) },
            label = stringResource(R.string.notice_poll_question)
        )
        for (index in poll.options.indices) {
            OptionRow(poll, index, onChange)
        }
        if (poll.options.size < PollDraft.MAX_OPTIONS) {
            AddOptionButton { onChange(poll.withNewOption()) }
        }
    }
}

@Composable
private fun OptionRow(poll: PollDraft, index: Int, onChange: (PollDraft) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            NoticeField(
                value = poll.options[index],
                onChange = { onChange(poll.withOption(index, it)) },
                label = stringResource(R.string.notice_poll_option, index + 1)
            )
        }
        if (poll.options.size > PollDraft.MIN_OPTIONS) {
            val removeLabel = stringResource(R.string.notice_poll_remove_option, index + 1)
            IconButton(onClick = { onChange(poll.withoutOption(index)) }) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = removeLabel)
            }
        }
    }
}

@Composable
private fun AddOptionButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(Sizes.inlineIcon)
        )
        Spacer(Modifier.width(Spacing.dp8))
        Text(stringResource(R.string.notice_poll_add_option))
    }
}

/** A date, a time and a place. */
@Composable
fun EventEditor(event: EventDraft, onChange: (EventDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        DateField(event.date) { onChange(event.copy(date = it)) }
        TimeField(event.time) { onChange(event.copy(time = it)) }
        NoticeField(
            value = event.place,
            onChange = { onChange(event.copy(place = it)) },
            label = stringResource(R.string.notice_event_place)
        )
    }
}
