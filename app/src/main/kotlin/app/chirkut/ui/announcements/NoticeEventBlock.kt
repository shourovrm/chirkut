package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** When and where, with a Going button that the reader can switch on and off. */
@Composable
fun EventBlock(event: NoticeEvent, onChange: (NoticeEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        EventLine(R.drawable.ic_calendar_today, event.whenText)
        if (event.place.isNotBlank()) EventLine(R.drawable.ic_location_on, event.place)
        GoingRow(event, onChange)
    }
}

@Composable
private fun EventLine(icon: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(Sizes.inlineIcon),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun GoingRow(event: NoticeEvent, onChange: (NoticeEvent) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        FilledTonalButton(
            onClick = { onChange(event.toggleGoing()) },
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            if (event.isGoing) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(Sizes.inlineIcon)
                )
                Spacer(Modifier.width(Spacing.dp8))
            }
            Text(stringResource(R.string.notice_going))
        }
        Text(
            text = stringResource(R.string.notice_going_count, event.going),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
