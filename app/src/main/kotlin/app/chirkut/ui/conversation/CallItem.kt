package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.ui.calls.DirectionAndTime
import app.chirkut.ui.calls.kindLabel
import app.chirkut.ui.calls.lengthOf
import app.chirkut.ui.calls.toRecord
import app.chirkut.ui.theme.Spacing
import java.time.LocalDateTime

/** A call in the middle of the chat: its kind, how long it ran or that it was missed, and when. */
@Composable
fun CallItem(call: CallHistoryEntry) {
    val record = call.toRecord(LocalDateTime.now(), stringResource(R.string.calls_yesterday))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(
                R.string.call_tile_label,
                stringResource(kindLabel(record)),
                lengthOf(call)
            ),
            style = MaterialTheme.typography.bodyMedium
        )
        DirectionAndTime(record)
    }
}
