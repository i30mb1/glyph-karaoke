package n7.glyphkaraoke

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import n7.glyph.ui.toy.ToyEngine
import n7.glyph.ui.toy.ToyStage
import n7.glyphkaraoke.game.KaraokeEngine

/**
 * The toy on the screen, in colour when [colors]: the shared [ToyStage] draws white LEDs, as they are on the phone, and the
 * colours of the engine's last frame ([KaraokeEngine.colors]) are laid over them cell by cell as a filter.
 */
@Composable
fun ColorStage(engine: KaraokeEngine, colors: Boolean, matrixSize: Dp, contentDescription: String?, modifier: Modifier = Modifier) {
    val tint = remember(engine) { TintedEngine(engine) }
    ToyStage(
        engine = tint,
        holdLabel = null,
        matrixSize = matrixSize,
        contentDescription = contentDescription,
        modifier = if (!colors) modifier else modifier
            // a layer of its own: the filter colours only the matrix, not the screen behind it
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                tint.frames.intValue // a new frame draws the colours again
                val unit = size.minDimension / LENS_SPAN
                val left = (size.width - 25 * unit) / 2
                val top = (size.height - 25 * unit) / 2
                for (i in 0 until 625) {
                    val rgb = tint.colorAt(i)
                    if (rgb == 0xFFFFFF) continue
                    drawRect(Color(0xFF000000.toInt() or rgb), Offset(left + i % 25 * unit, top + i / 25 * unit), Size(unit, unit), blendMode = BlendMode.Modulate)
                }
            },
    )
}

/** The width of the shared matrix with its glass, in cells ([n7.glyph.ui.components.GlyphMatrix]). */
private const val LENS_SPAN = 28.2f

/** [engine] with its last frame kept for the colours. */
private class TintedEngine(private val engine: KaraokeEngine) : ToyEngine by engine {
    val frames = mutableIntStateOf(0)
    private var values = IntArray(625)

    override fun frame(dtMs: Long): IntArray = engine.frame(dtMs).also { values = it; frames.intValue++ }

    /** The colour of cell [i]; an unlit one takes it from its brightest neighbour, whose glow falls on it. */
    fun colorAt(i: Int): Int {
        if (values[i] > 0) return engine.colors[i]
        var best = -1
        val x = i % 25
        if (x > 0) best = i - 1
        if (x < 24 && (best < 0 || values[i + 1] > values[best])) best = i + 1
        if (i >= 25 && values[i - 25] > values[best]) best = i - 25
        if (i < 600 && values[i + 25] > values[best]) best = i + 25
        return if (values[best] > 0) engine.colors[best] else 0xFFFFFF
    }
}
