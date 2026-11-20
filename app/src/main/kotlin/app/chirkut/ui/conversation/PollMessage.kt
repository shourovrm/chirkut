package app.chirkut.ui.conversation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

@Composable
fun PollMessage(content: PollContent, onVote: ((Int) -> Unit)?) {
    val total = content.options.sumOf { it.votes }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Text(text = content.question, style = MaterialTheme.typography.bodyLarge)
        content.options.forEachIndexed { index, option ->
            PollOptionRow(option, total, onVote?.let { vote -> { vote(index) } })
        }
        Text(
            text = pluralStringResource(R.plurals.conversation_votes, total, total),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PollOptionRow(option: PollOption, total: Int, onClick: (() -> Unit)?) {
    val tappable = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Column(modifier = tappable, verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            VoteMark(option.ownVote)
            Text(
                text = option.text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(text = option.votes.toString(), style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { option.votes.toFloat() / maxOf(total, 1) },
            modifier = Modifier.fillMaxWidth(),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}

@Composable
private fun VoteMark(ownVote: Boolean) {
    if (ownVote) {
        Icon(
            painter = painterResource(R.drawable.ic_check_circle_filled),
            contentDescription = stringResource(R.string.conversation_your_vote),
            modifier = Modifier.size(Sizes.inlineIcon),
            tint = MaterialTheme.colorScheme.primary
        )
    } else {
        Icon(
            painter = painterResource(R.drawable.ic_radio_button_unchecked),
            contentDescription = null,
            modifier = Modifier.size(Sizes.inlineIcon),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
