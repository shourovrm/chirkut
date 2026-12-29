package app.chirkut.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** A row with an icon. [end] is what stands at its end, such as a [RowValue]. */
@Composable
fun PageRow(label: RowLabel, onClick: () -> Unit, end: @Composable (() -> Unit)? = null) {
    LabelledRow(label, Modifier.clickable(onClick = onClick), end)
}

@Composable
fun PageSwitchRow(label: RowLabel, checked: Boolean, onChange: (Boolean) -> Unit) {
    val modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange)
    LabelledRow(label, modifier) { Switch(checked = checked, onCheckedChange = null) }
}

@Composable
internal fun LabelledRow(label: RowLabel, modifier: Modifier, end: @Composable (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(label.text),
                color = if (label.loss) colors.error else colors.onSurface
            )
        },
        leadingContent = {
            Icon(
                painter = painterResource(label.icon),
                contentDescription = null,
                tint = if (label.loss) colors.error else colors.onSurfaceVariant
            )
        },
        trailingContent = end,
        modifier = modifier
    )
}

/** What a row is set to, at its end. */
@Composable
fun RowValue(text: String) {
    Text(
        text = text,
        modifier = Modifier.widthIn(max = Sizes.rowValueMaxWidth),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** The arrow at the end of a row that opens the page of a community. */
@Composable
fun OpensMark() {
    Icon(
        painter = painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** The line between two groups of rows. */
@Composable
fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = Spacing.dp8),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

/** How many wait or are unread; nothing when there are none. */
@Composable
fun CountBadge(count: Int) {
    if (count == 0) return
    Badge(
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary
    ) {
        Text(count.toString())
    }
}
