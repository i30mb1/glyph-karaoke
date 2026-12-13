package n7.glyphkaraoke

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import n7.glyph.ui.components.GlyphMatrix
import n7.glyph.ui.components.N7Button
import n7.glyph.ui.components.N7ButtonVariant
import n7.glyph.ui.components.SectionLabel
import n7.glyph.ui.matrix.Cell
import n7.glyph.ui.support.Supporter
import n7.glyph.ui.support.SupporterDialog
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.Unlocks

/**
 * The board of the pause animations, after the Nursery of Glyph Pet: every animation a tile, four to a row on a phone
 * and more on a wide window. An open one shows its picture, and a tap plays it on the tile; one not opened yet is a dim
 * question mark, and a tap tells when it opens. One opens on every day a song plays ([UnlockStore]); Supporter opens
 * them all at once, the last three only so.
 */
@Composable
internal fun AnimationsBoard(supporter: Supporter, perks: List<String>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { UnlockStore(context) }
    val owned by supporter.owned.collectAsState()
    val price by supporter.price.collectAsState()
    // the toy counts a day while this screen is open, and the day itself turns over
    val changes by UnlockStore.changes.collectAsState()
    val today by produceState(UnlockStore.today()) { while (true) { delay(30_000); value = UnlockStore.today() } }
    val days = remember(changes) { store.days }
    val fresh = remember(changes, today) { store.openedOn(today) }
    val open = remember(days, owned) { Unlocks.open(days, owned) }
    val all = Unlocks.DAILY + Unlocks.GIFT

    val stills = remember { all.associateWith { cells(Unlocks.still(it)) } }
    val unknown = remember { cells(Unlocks.locked()) }
    // the tile that plays, and the locked one that was asked about: both by name, so a turn of the screen keeps them
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    var buying by rememberSaveable { mutableStateOf(false) }
    val live by produceState<List<Cell>?>(null, playing) {
        val kind = all.firstOrNull { it.name == playing }
        if (kind == null) { value = null; return@produceState }
        val start = withFrameNanos { it }
        while (true) {
            val t = (withFrameNanos { it } - start) / 1e6
            if (t >= Unlocks.LOOP_MS) break
            value = cells(Unlocks.frame(kind, t))
            delay(40)
        }
        value = null
        playing = null
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(stringResource(R.string.board_title), Modifier.weight(1f))
            SectionLabel(stringResource(R.string.board_count, open.size, all.size))
        }
        val askedKind = all.firstOrNull { it.name == asked && it !in open }
        val status = when {
            askedKind != null && askedKind in Unlocks.GIFT -> stringResource(R.string.board_gift_hint)
            askedKind != null -> (Unlocks.daysLeft(askedKind, days) ?: 0).let { pluralStringResource(R.plurals.board_wait, it, it) }
            owned -> stringResource(R.string.board_all_supporter)
            days >= Unlocks.ORDER.size -> stringResource(R.string.board_all_free)
            fresh != null -> stringResource(R.string.board_opened_today, stringResource(name(fresh)))
            else -> stringResource(R.string.board_play)
        }
        Text(status, style = N7Type.BodyS, color = N7Colors.InkMuted)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = ((maxWidth + TILE_GAP) / (TILE_MIN + TILE_GAP)).toInt().coerceIn(4, 8)
            Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                @Composable
                fun rows(kinds: List<Inter>) = kinds.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                        row.forEach { kind ->
                            val isOpen = kind in open
                            val label = stringResource(name(kind))
                            val caption = when {
                                isOpen -> label
                                kind in Unlocks.GIFT -> stringResource(R.string.board_gift)
                                kind == Unlocks.ORDER.getOrNull(days) -> stringResource(R.string.board_next)
                                else -> null
                            }
                            Tile(
                                cells = if (!isOpen) unknown else if (playing == kind.name) live ?: stills.getValue(kind) else stills.getValue(kind),
                                caption = caption,
                                bright = isOpen && (kind == fresh || playing == kind.name),
                                framed = kind == fresh || (!isOpen && asked == kind.name),
                                description = if (isOpen) label else stringResource(R.string.board_locked),
                                onClick = {
                                    if (isOpen) { asked = null; playing = if (playing == kind.name) null else kind.name }
                                    else { playing = null; asked = if (asked == kind.name) null else kind.name }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                rows(Unlocks.DAILY)
                SectionLabel(stringResource(R.string.board_gift_title), Modifier.padding(top = 8.dp))
                rows(Unlocks.GIFT)
            }
        }
        if (!owned) {
            N7Button(
                text = stringResource(R.string.board_open_all),
                variant = N7ButtonVariant.Secondary,
                onClick = { buying = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (BuildConfig.DEBUG) {
            Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                N7Button(text = "Debug: +1 day", variant = N7ButtonVariant.Secondary, onClick = { store.debugSet(days + 1) }, modifier = Modifier.weight(1f))
                N7Button(text = "Debug: day 0", variant = N7ButtonVariant.Secondary, onClick = { store.debugSet(0) }, modifier = Modifier.weight(1f))
            }
        }
    }
    if (buying) {
        SupporterDialog(
            owned = owned,
            price = price,
            perks = perks,
            onBuy = {
                buying = false
                context.findActivity()?.let(supporter::buy)
            },
            onDismiss = { buying = false },
        )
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
    Inter.HOURGLASS -> R.string.inter_hourglass
    Inter.FISH -> R.string.inter_fish
    Inter.UFO -> R.string.inter_ufo
    Inter.DANCER -> R.string.inter_dancer
    Inter.BUNNIES -> R.string.inter_bunnies
    Inter.SPEAKERS -> R.string.inter_speakers
    Inter.DISCO -> R.string.inter_disco
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
