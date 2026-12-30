package app.chirkut.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.ui.theme.Spacing

/** What a strip above the chats says. */
class Strip(@DrawableRes val icon: Int, val title: String, val line: String)

/** A strip with its buttons below the text. An empty line takes no room. */
@Composable
fun StripCard(strip: Strip, buttons: @Composable RowScope.() -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp16, vertical = Spacing.dp4),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            Icon(painter = painterResource(strip.icon), contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp4)) {
                Text(text = strip.title, style = MaterialTheme.typography.titleSmall)
                if (strip.line.isNotEmpty()) {
                    Text(text = strip.line, style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.dp8),
                    content = buttons
                )
            }
        }
    }
}

/** Something to know before the chats, on a pale ground above them. [end] stands at its end. */
@Composable
fun StripBar(strip: Strip, onClick: () -> Unit, end: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.dp16, vertical = Spacing.dp4),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.dp16, vertical = Spacing.dp8),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp16),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(strip.icon), contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strip.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(text = strip.line, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            end()
        }
    }
}
