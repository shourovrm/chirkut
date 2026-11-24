package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

private const val PER_ROW = 2
private const val LABEL_SCRIM_ALPHA = 0.45f

/** One tile of a video call: whose it is, the label under it, and their picture if any. */
private class Tile(val party: CallParty, val label: String, val feed: VideoFeed?)

/**
 * The pictures of a video call with several people, two to a row: two others one above the
 * other, or three others and [own] in a grid of four. [own] is null when our picture sits in
 * the corner instead.
 */
@Composable
fun VideoTiles(people: List<OnCall>, own: VideoFeed?, modifier: Modifier = Modifier) {
    val tiles = people.map { Tile(it.party, tileLabel(it), it.feed) }.toMutableList()
    val ownParty = rememberOwnParty()
    if (own != null && ownParty != null) {
        tiles += Tile(ownParty, stringResource(R.string.call_you), own)
    }
    val rows = if (own == null) tiles.map { listOf(it) } else tiles.chunked(PER_ROW)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        for (row in rows) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
            ) {
                for (tile in row) {
                    key(tile.party.memberKey.toHexString()) { TileView(tile, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun tileLabel(person: OnCall): String {
    val line = personLine(person.phase)
    if (line.isEmpty()) return person.party.name
    return stringResource(R.string.call_tile_label, person.party.name, line)
}

// Without a picture, the person's photo stands on a plain tile.
@Composable
private fun TileView(tile: Tile, modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        val feed = tile.feed
        if (feed?.track != null) {
            VideoView(feed, Modifier.fillMaxSize())
        } else {
            Box(modifier = Modifier.align(Alignment.Center)) {
                PersonAvatar(tile.party.memberKey, Sizes.profileRowAvatar) {
                    Avatar(tile.party.initials, tile.party.colorIndex, Sizes.profileRowAvatar)
                }
            }
        }
        Text(
            text = tile.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(Spacing.dp8)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = LABEL_SCRIM_ALPHA))
                .padding(horizontal = Spacing.dp8, vertical = Spacing.dp4)
        )
    }
}
