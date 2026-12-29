package app.chirkut.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.ui.theme.PeopleSizes
import app.chirkut.ui.theme.Spacing

/** The main actions of a page, side by side. */
@Composable
fun ActionTiles(actions: List<PageAction>) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.dp16),
        horizontalArrangement = Arrangement.spacedBy(
            Spacing.dp16,
            Alignment.CenterHorizontally
        )
    ) {
        for (action in actions) ActionTile(action)
    }
}

@Composable
private fun ActionTile(action: PageAction) {
    Surface(
        onClick = action.onClick,
        modifier = Modifier.width(PeopleSizes.actionTile),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier.padding(Spacing.dp8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
        ) {
            Icon(painter = painterResource(action.icon), contentDescription = null)
            Text(
                text = stringResource(action.label),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
