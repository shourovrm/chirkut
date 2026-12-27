package app.chirkut.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.callColors

// Up to this many tiles stand one above the other, and up to this many in two columns.
private const val MOST_IN_ONE_COLUMN = 2
private const val MOST_IN_TWO_COLUMNS = 8
private const val MOST_COLUMNS = 3
private const val LABEL_SCRIM_ALPHA = 0.45f

/** One tile of a video call: whose it is, the label on it, their picture if any, their voice. */
private class Tile(val party: CallParty, val label: String, val feed: VideoFeed?, val voice: Voice)

/** Our own tile: our picture, if we send one, and whether we are muted. */
class OwnTile(val feed: VideoFeed?, val muted: Boolean)

/**
 * The pictures of a video call with several people, all on screen at once: the more there
 * are, the more columns. [own] is null when we have no tile here.
 */
@Composable
fun VideoTiles(people: List<OnCall>, own: OwnTile?, modifier: Modifier = Modifier) {
    val tiles = people.map { Tile(it.party, tileLabel(it), it.feed, it.voice) }.toMutableList()
    val ownParty = rememberOwnParty()
    if (own != null && ownParty != null) {
        val voice = Voice(own.muted, speaking = false)
        tiles += Tile(ownParty, stringResource(R.string.call_you), own.feed, voice)
    }
    val rows = tiles.chunked(columnsFor(tiles.size))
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

private fun columnsFor(tiles: Int): Int = when {
    tiles <= MOST_IN_ONE_COLUMN -> 1
    tiles <= MOST_IN_TWO_COLUMNS -> 2
    else -> MOST_COLUMNS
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
            .background(callColors().watermark)
            .speakingOutline(tile.voice.speaking, MaterialTheme.shapes.large)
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
        TileLabel(tile, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun TileLabel(tile: Tile, modifier: Modifier) {
    val color = callColors().content
    Row(
        modifier = modifier
            .padding(Spacing.dp8)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = LABEL_SCRIM_ALPHA))
            .padding(horizontal = Spacing.dp8, vertical = Spacing.dp4),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (tile.voice.muted) {
            Icon(
                painter = painterResource(R.drawable.ic_mic_off),
                contentDescription = stringResource(R.string.call_muted),
                modifier = Modifier.size(Sizes.inlineIcon),
                tint = color
            )
        }
        Text(
            text = tile.label,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
