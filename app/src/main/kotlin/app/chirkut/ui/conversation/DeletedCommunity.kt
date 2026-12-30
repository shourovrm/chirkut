package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.theme.Spacing

/**
 * The name of the shown community when it was deleted and there was no copy to move to, so
 * nothing can be sent or called in it any more; otherwise null.
 */
@Composable
internal fun rememberDeletedCommunity(): String? {
    val community by rememberCommunity()
    return community?.takeIf { it.home.gone }?.name
}

/** Stands in place of the message field of a chat in the deleted community [name]. */
@Composable
internal fun DeletedCommunityLine(name: String) {
    Text(
        text = stringResource(R.string.community_deleted, name),
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.dp16),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}
