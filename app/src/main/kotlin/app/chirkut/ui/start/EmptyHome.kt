package app.chirkut.ui.start

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

/** The Chats tab of a person in no community: the two ways to get one, and how they work. */
@Composable
fun EmptyHome(
    onJoin: () -> Unit,
    onStart: () -> Unit,
    onHowItWorks: () -> Unit,
    modifier: Modifier = Modifier
) {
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            ChoiceTile(
                onClick = onJoin,
                icon = R.drawable.ic_qr_code_scanner,
                label = R.string.action_join_community,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.weight(1f)
            )
            ChoiceTile(
                onClick = onStart,
                icon = R.drawable.ic_add,
                label = R.string.start_action_start,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        TextButton(onClick = onHowItWorks) {
            Text(stringResource(R.string.start_action_how_it_works))
        }
        Spacer(Modifier.weight(1f))
    }
}

/** A large tappable tile: an icon above its label. */
@Composable
private fun ChoiceTile(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    @StringRes label: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.dp16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(Spacing.dp48)
            )
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}
