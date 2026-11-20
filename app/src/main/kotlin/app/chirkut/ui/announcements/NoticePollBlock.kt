package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** A question with its options, a bar for each count and the reader's vote marked. */
@Composable
fun PollBlock(poll: NoticePoll, onChange: (NoticePoll) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        Text(poll.question, style = MaterialTheme.typography.titleMedium)
        for (index in poll.options.indices) {
            PollOptionRow(poll, index, onVote = { onChange(poll.voteFor(index)) })
        }
        Text(
            text = stringResource(R.string.notice_voted_count, poll.totalVotes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PollOptionRow(poll: NoticePoll, index: Int, onVote: () -> Unit) {
    val selected = poll.votedIndex == index
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Spacing.dp48)
            .selectable(selected = selected, onClick = onVote, role = Role.RadioButton),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            VoteMark(selected)
            Text(
                text = poll.options[index].text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(poll.options[index].votes.toString(), style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { poll.shareOf(index) },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}

@Composable
private fun VoteMark(selected: Boolean) {
    if (selected) {
        Icon(
            painter = painterResource(R.drawable.ic_check_circle_filled),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    } else {
        Icon(
            painter = painterResource(R.drawable.ic_radio_button_unchecked),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
