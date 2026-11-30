package app.chirkut.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.chirkut.appearance.ChatSkin

// The motifs are drawn once behind the messages, in one quiet tone, and do not scroll.
// Chirkut has none.

private val waveRow = 48.dp
private val waveLength = 64.dp
private val waveRise = 8.dp
private val waveStroke = 2.dp
private val dotRadius = 2.dp
private val fieldGap = 24.dp
private val skyGap = 64.dp
private val petalTile = 72.dp
private val petalWidth = 8.dp
private val petalLength = 16.dp
private val leafTile = 56.dp
private val leafWidth = 12.dp
private val leafLength = 24.dp

private const val PETAL_COUNT = 5
private const val PETAL_ANGLE = 72f
private const val LEAF_ANGLE = -30f

internal fun Modifier.skinPattern(skin: ChatSkin, color: Color): Modifier = drawBehind {
    when (skin) {
        ChatSkin.Chirkut -> Unit
        ChatSkin.River -> drawWaves(color)
        ChatSkin.Mustard -> drawDots(color, fieldGap, dotRadius)
        ChatSkin.FlameTree -> drawPetals(color)
        ChatSkin.TeaGarden -> drawLeaves(color)
        ChatSkin.Dusk -> drawDots(color, skyGap, dotRadius)
    }
}

// Calls draw with the centre of each tile of a grid. Every second row is shifted half a tile.
private fun DrawScope.forEachTile(tile: Dp, draw: (Offset) -> Unit) {
    val step = tile.toPx()
    val rows = (size.height / step).toInt() + 1
    val columns = (size.width / step).toInt() + 1
    for (row in 0 until rows) {
        val shift = if (row % 2 == 0) 0f else step / 2
        for (column in 0 until columns) {
            draw(Offset(column * step + shift, row * step + step / 2))
        }
    }
}

private fun DrawScope.drawWaves(color: Color) {
    val row = waveRow.toPx()
    var y = row / 2
    while (y < size.height) {
        drawPath(wave(y), color, style = Stroke(width = waveStroke.toPx()))
        y += row
    }
}

// One line across the width: crests and troughs of equal height, one after the other.
private fun DrawScope.wave(y: Float): Path {
    val half = waveLength.toPx() / 2
    val path = Path()
    path.moveTo(0f, y)
    var rise = -waveRise.toPx()
    var x = 0f
    while (x < size.width) {
        path.relativeQuadraticTo(half / 2, rise, half, 0f)
        rise = -rise
        x += half
    }
    return path
}

private fun DrawScope.drawDots(color: Color, gap: Dp, radius: Dp) {
    forEachTile(gap) { centre -> drawCircle(color, radius.toPx(), centre) }
}

// Five petals around each centre, each an oval turned a fifth of a circle further.
private fun DrawScope.drawPetals(color: Color) {
    val petal = Size(petalWidth.toPx(), petalLength.toPx())
    forEachTile(petalTile) { centre ->
        for (index in 0 until PETAL_COUNT) {
            rotate(degrees = index * PETAL_ANGLE, pivot = centre) {
                val topLeft = Offset(centre.x - petal.width / 2, centre.y - petal.height)
                drawOval(color, topLeft, petal)
            }
        }
    }
}

private fun DrawScope.drawLeaves(color: Color) {
    val length = leafLength.toPx()
    val width = leafWidth.toPx()
    val leaf = Path()
    leaf.moveTo(0f, 0f)
    leaf.quadraticTo(length / 2, -width, length, 0f)
    leaf.quadraticTo(length / 2, width, 0f, 0f)
    forEachTile(leafTile) { centre ->
        withTransform({
            translate(centre.x - length / 2, centre.y)
            rotate(LEAF_ANGLE, Offset(length / 2, 0f))
        }) { drawPath(leaf, color) }
    }
}
