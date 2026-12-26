package app.chirkut.ui.people

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

/** One row of a member's profile: what it is about and, below, how it is set now. */
internal data class RowContent(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val supporting: String? = null
)

@Composable
internal fun InfoRow(content: RowContent, onClick: () -> Unit) {
    val supporting = content.supporting
    ListItem(
        headlineContent = { Text(stringResource(content.label)) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = if (supporting == null) {
            null
        } else {
            { Text(supporting) }
        },
        leadingContent = {
            Icon(
                painter = painterResource(content.icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}
