package app.chirkut.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.chirkut.ui.theme.Spacing

/** The quiet heading of a group of rows. */
@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(
            start = Spacing.dp16,
            top = Spacing.dp16,
            end = Spacing.dp16,
            bottom = Spacing.dp4
        ),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
