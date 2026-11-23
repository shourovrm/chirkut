package app.chirkut.ui.start

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.ui.call.Watermark
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.StartCallsSizes

/** The two colours of a choice tile: its ground and what is drawn on it. */
private class TileColors(val container: Color, val content: Color)

/** The Chats tab of a person in no community: the two ways to get one, and how they work. */
@Composable
fun EmptyHome(actions: EmptyHomeActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Watermark(
            modifier = Modifier.size(StartCallsSizes.emptyHomeLogo),
            ground = MaterialTheme.colorScheme.surface
        )
        Text(
            text = stringResource(R.string.empty_home_title),
            style = MaterialTheme.typography.titleMedium
        )
        ChoiceTiles(actions)
        TextButton(onClick = actions.onHowItWorks) {
            Text(stringResource(R.string.start_action_how_it_works))
        }
        Spacer(Modifier.weight(1f))
    }
}

/** One choice of the empty Chats tab: its icon, its label and where it leads. */
private class TileChoice(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val onClick: () -> Unit
)

// Join is the filled tile, Start the quiet one; both are as tall as the taller label needs.
@Composable
private fun ChoiceTiles(actions: EmptyHomeActions) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        ChoiceTile(
            TileChoice(
                R.drawable.ic_qr_code_scanner,
                R.string.action_join_community,
                actions.onJoin
            ),
            TileColors(colors.primary, colors.onPrimary)
        )
        ChoiceTile(
            TileChoice(R.drawable.ic_add, R.string.start_action_start, actions.onStart),
            TileColors(colors.surfaceContainerHigh, colors.onSurface)
        )
    }
}

/** A large tappable tile: an icon above its label, sharing the row's width with the other. */
@Composable
private fun RowScope.ChoiceTile(choice: TileChoice, colors: TileColors) {
    Surface(
        onClick = choice.onClick,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        shape = MaterialTheme.shapes.large,
        color = colors.container,
        contentColor = colors.content
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.dp16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            Icon(
                painter = painterResource(choice.icon),
                contentDescription = null,
                modifier = Modifier.size(Spacing.dp48)
            )
            Text(
                text = stringResource(choice.label),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}
