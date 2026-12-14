package n7.glyphkaraoke

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import n7.glyph.ui.components.GlyphMatrix
import n7.glyph.ui.components.SectionLabel
import n7.glyph.ui.matrix.Cell
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.Tiles

/**
 * The board of the pause animations, after the Nursery of Glyph Pet: every animation a tile, four to a row on a phone
 * and more on a wide window. All are open; a tile shows its picture, and a tap plays it on the tile.
 */
@Composable
internal fun AnimationsBoard(modifier: Modifier = Modifier) {
    val all = Tiles.ALL
    val stills = remember { all.associateWith { cells(Tiles.still(it)) } }
    // the tile that plays, by name, so a turn of the screen keeps it
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    val live by produceState<List<Cell>?>(null, playing) {
        val kind = all.firstOrNull { it.name == playing }
        if (kind == null) { value = null; return@produceState }
        val start = withFrameNanos { it }
        while (true) {
            val t = (withFrameNanos { it } - start) / 1e6
            if (t >= Tiles.LOOP_MS) break
            value = cells(Tiles.frame(kind, t))
            delay(40)
        }
        value = null
        playing = null
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(R.string.board_title))
        Text(stringResource(R.string.board_hint), style = N7Type.BodyS, color = N7Colors.InkMuted)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = ((maxWidth + TILE_GAP) / (TILE_MIN + TILE_GAP)).toInt().coerceIn(4, 8)
            Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                all.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                        row.forEach { kind ->
                            val label = stringResource(name(kind))
                            val on = playing == kind.name
                            Tile(
                                cells = if (on) live ?: stills.getValue(kind) else stills.getValue(kind),
                                caption = label,
                                bright = on,
                                framed = on,
                                description = label,
                                onClick = { playing = if (on) null else kind.name },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

private val TILE_GAP = 6.dp
private val TILE_MIN = 72.dp
private val TILE_MATRIX = 52.dp
private val TILE_HEIGHT = 88.dp

/** One animation: its picture and its name under it; [framed] marks the one opened today or asked about. */
@Composable
private fun Tile(cells: List<Cell>, caption: String?, bright: Boolean, framed: Boolean, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .height(TILE_HEIGHT)
            .clip(RoundedCornerShape(16.dp))
            .background(N7Colors.SurfaceRaised)
            .then(if (framed) Modifier.border(1.dp, N7Colors.ControlBorder, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        GlyphMatrix(cells = cells, modifier = Modifier.size(TILE_MATRIX), lens = false, glow = false)
        if (caption != null) {
            Text(
                caption,
                style = N7Type.Caption,
                color = if (bright) N7Colors.Ink else N7Colors.InkSubtle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun cells(frame: FloatArray): List<Cell> = buildList {
    for (i in frame.indices) if (frame[i] > 0f) add(Cell(i % 25, i / 25, frame[i].coerceIn(0.12f, 1f)))
}

private fun name(kind: Inter): Int = when (kind) {
    Inter.RIPPLE -> R.string.inter_ripple
    Inter.VINYL -> R.string.inter_vinyl
    Inter.EQ -> R.string.inter_eq
    Inter.WARP -> R.string.inter_warp
    Inter.COMET -> R.string.inter_comet
    Inter.FIREWORKS -> R.string.inter_fireworks
    Inter.SPIRAL -> R.string.inter_spiral
    Inter.ECG -> R.string.inter_ecg
    Inter.RAIN -> R.string.inter_rain
    Inter.CUBE -> R.string.inter_cube
    Inter.WAVE -> R.string.inter_wave
    Inter.TENNIS -> R.string.inter_tennis
    Inter.GLOBE -> R.string.inter_globe
    Inter.RADAR -> R.string.inter_radar
    Inter.MATRIX -> R.string.inter_matrix
    Inter.DNA -> R.string.inter_dna
    Inter.LAVA -> R.string.inter_lava
    Inter.SNAKE -> R.string.inter_snake
    Inter.CRADLE -> R.string.inter_cradle
    Inter.TUNNEL -> R.string.inter_tunnel
    Inter.KALEIDO -> R.string.inter_kaleido
    Inter.FLAME -> R.string.inter_flame
    Inter.UFO -> R.string.inter_ufo
}
