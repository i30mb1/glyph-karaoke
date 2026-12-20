package n7.glyphkaraoke

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import n7.glyph.ui.components.GlyphMatrix
import n7.glyph.ui.components.N7Card
import n7.glyph.ui.matrix.Cell
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7GlyphTheme
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.game.Found
import n7.glyphkaraoke.game.FoundPics
import n7.glyphkaraoke.game.Pic
import n7.glyphkaraoke.game.PicTiles

/**
 * The collection of pictures on a screen of its own (owner, 14.12.2026): a tile for every picture a song can bring. A found
 * one shows its picture, its name and the word that first brought it; a tap plays it, the next of its looks seen each time.
 * One not found yet is a dim outline with a question mark. Found first, the latest at the top (what was just met is where the
 * eye lands); then the rest in the app's own order. Columns follow the window's width.
 */
class CollectionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { N7GlyphTheme { CollectionScreen(onBack = ::finish) } }
    }

    // like the other screens: the widget waits behind it
    override fun onStart() {
        super.onStart()
        n7.glyphkaraoke.widget.WidgetDriver.coveredBy(this, true)
    }

    override fun onStop() {
        super.onStop()
        n7.glyphkaraoke.widget.WidgetDriver.coveredBy(this, false)
    }
}

@Composable
private fun CollectionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val found by remember { PictureBook.load(context) }.collectAsState()
    val order = remember(found) { Pic.entries.sortedWith(compareBy<Pic>({ it !in found }, { -(found[it]?.at ?: 0L) }, { it.ordinal })) }
    // the tile that plays and how many times it was asked, by name, so a turn of the screen keeps it
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    var taps by rememberSaveable { mutableStateOf(0) }
    val grid = rememberLazyGridState()
    // every still drawn once, off the main thread, as soon as the screen opens: scrolling then only shows ready bitmaps
    val tilePx = with(LocalDensity.current) { TILE_MATRIX.roundToPx() }
    LaunchedEffect(found, tilePx) {
        withContext(Dispatchers.Default) {
            for (pic in order) found[pic].let { f -> TileArt.draw(pic, if (f != null) firstLook(pic, f) else 0, f != null, tilePx) }
        }
    }

    Surface(Modifier.fillMaxSize(), color = N7Colors.Ground) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars), contentAlignment = Alignment.TopCenter) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(TILE_MIN),
                state = grid,
                modifier = Modifier.widthIn(max = 1100.dp).fillMaxWidth().fillMaxHeight(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { Header(found.size, onBack) }
                item(span = { GridItemSpan(maxLineSpan) }) { ShowAwards() }
                items(order, key = { it.name }) { pic ->
                    val f = found[pic]
                    PicTile(pic, f, playing = playing == pic.name, taps = taps) {
                        if (playing == pic.name) playing = null else { playing = pic.name; taps++ }
                    }
                }
            }
        }
    }
    // a tile plays once and stops by itself
    if (playing != null) {
        androidx.compose.runtime.LaunchedEffect(playing, taps) {
            delay(PicTiles.PLAY_MS.toLong())
            playing = null
        }
    }
}

@Composable
private fun Header(count: Int, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val back = stringResource(R.string.collection_back)
            Box(
                Modifier.size(44.dp).clip(CircleShape).border(1.dp, N7Colors.ControlBorder, CircleShape)
                    .clickable(role = Role.Button, onClickLabel = back, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = back, tint = N7Colors.Ink, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.padding(start = 14.dp)) {
                Text(stringResource(R.string.collection_title), style = N7Type.Title, color = N7Colors.Ink)
                Text(stringResource(R.string.collection_count, count, FoundPics.TOTAL), style = N7Type.BodyS, color = N7Colors.InkMuted)
            }
        }
        Progress(count, Modifier.fillMaxWidth())
        Text(stringResource(R.string.collection_hint), style = N7Type.BodyS, color = N7Colors.InkSubtle)
    }
}

/** How much of the collection is found: a thin bar. */
@Composable
private fun Progress(count: Int, modifier: Modifier = Modifier) {
    Box(modifier.height(3.dp).clip(RoundedCornerShape(2.dp)).background(N7Colors.ControlBorder)) {
        Box(Modifier.fillMaxWidth(count / FoundPics.TOTAL.toFloat()).fillMaxHeight().background(N7Colors.Ink))
    }
}

private val TILE_MIN = 112.dp
private val TILE_HEIGHT = 148.dp
private val TILE_MATRIX = 64.dp

@Composable
private fun PicTile(pic: Pic, found: Found?, playing: Boolean, taps: Int, onClick: () -> Unit) {
    val name = stringResource(picName(pic))
    val unknown = stringResource(R.string.collection_unknown)
    val looks = FoundPics.looks(pic)
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    val today = found != null && sameDay(found.at, System.currentTimeMillis())
    val shape = RoundedCornerShape(16.dp)
    // the looks seen, in turn: every tap plays the next one
    val seenLooks = remember(found) { (0 until looks).filter { found != null && found.looks and (1 shl it) != 0 }.ifEmpty { listOf(0) } }
    val look = seenLooks[taps % seenLooks.size]
    val px = with(LocalDensity.current) { TILE_MATRIX.roundToPx() }
    val stillLook = seenLooks.first()
    val still by produceState(TileArt.cached(pic, stillLook, found != null, px), pic, stillLook, found != null, px) {
        if (value == null) value = withContext(Dispatchers.Default) { TileArt.draw(pic, stillLook, found != null, px) }
    }
    val live by produceState<List<Cell>?>(null, playing, taps) {
        if (!playing) { value = null; return@produceState }
        val start = withFrameNanos { it }
        while (true) {
            val t = (withFrameNanos { it } - start) / 1e6
            if (t >= PicTiles.PLAY_MS) break
            value = cells(PicTiles.frame(pic, look, t))
            delay(40)
        }
        value = null
    }
    Column(
        Modifier
            .height(TILE_HEIGHT)
            .clip(shape)
            .background(N7Colors.SurfaceRaised)
            .then(
                when {
                    focused -> Modifier.border(2.dp, N7Colors.Ink, shape)
                    today || playing -> Modifier.border(1.dp, N7Colors.ControlBorder, shape)
                    else -> Modifier
                },
            )
            .then(if (found != null) Modifier.clickable(interactionSource = focus, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = if (found != null) "$name, ${found.word}" else unknown },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        // the live matrix only while it plays; a ready bitmap otherwise (a matrix per tile stuttered the scrolling)
        val now = live
        val art = still
        when {
            now != null -> GlyphMatrix(cells = now, modifier = Modifier.size(TILE_MATRIX), lens = false, glow = false)
            art != null -> Image(art, contentDescription = null, modifier = Modifier.size(TILE_MATRIX))
            else -> Spacer(Modifier.size(TILE_MATRIX))
        }
        if (found == null) {
            Text("?", style = N7Type.BodyS, color = N7Colors.InkSubtle, textAlign = TextAlign.Center)
        } else {
            Caption(name, N7Colors.Ink)
            Caption("«${found.word}»", N7Colors.InkSubtle)
            when {
                today -> Caption(stringResource(R.string.collection_today), N7Colors.InkMuted)
                looks > 1 -> Caption(stringResource(R.string.collection_looks, found.looksSeen, looks), N7Colors.InkSubtle)
            }
        }
    }
}

@Composable
private fun Caption(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(text, style = N7Type.Caption, color = color, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/**
 * The collection on the main screen, small (the owner took the big board of animations off it for taking too much room):
 * the count, a thin bar, the last few pictures found as tiny matrices; the whole card opens [CollectionActivity].
 */
@Composable
internal fun CollectionCard(onOpen: () -> Unit) {
    val context = LocalContext.current
    val found by remember { PictureBook.load(context) }.collectAsState()
    val recent = remember(found) { FoundPics(found).recent().take(RECENT) }
    val open = stringResource(R.string.collection_open)
    N7Card(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClickLabel = open, onClick = onOpen)) {
        Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.collection_title), style = N7Type.BodyS, color = N7Colors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (found.isEmpty()) stringResource(R.string.collection_empty) else stringResource(R.string.collection_count, found.size, FoundPics.TOTAL),
                        style = N7Type.Caption, color = N7Colors.InkSubtle, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    recent.forEach { pic -> MiniPic(pic, found.getValue(pic), 34.dp) }
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = N7Colors.InkSubtle, modifier = Modifier.padding(start = 4.dp).size(22.dp))
            }
            Progress(found.size, Modifier.fillMaxWidth())
        }
    }
}

private const val RECENT = 4

@Composable
private fun MiniPic(pic: Pic, found: Found, size: Dp) {
    val look = firstLook(pic, found)
    val px = with(LocalDensity.current) { size.roundToPx() }
    val still by produceState(TileArt.cached(pic, look, true, px), pic, look, px) {
        if (value == null) value = withContext(Dispatchers.Default) { TileArt.draw(pic, look, true, px) }
    }
    val art = still
    if (art != null) Image(art, contentDescription = null, modifier = Modifier.size(size)) else Spacer(Modifier.size(size))
}

/** The first look of [pic] that was seen: the one its still shows. */
private fun firstLook(pic: Pic, found: Found): Int = (0 until FoundPics.looks(pic)).firstOrNull { found.looks and (1 shl it) != 0 } ?: 0

internal fun cells(frame: FloatArray): List<Cell> = buildList {
    for (i in frame.indices) if (frame[i] > 0f) add(Cell(i % 25, i / 25, frame[i].coerceIn(0.12f, 1f)))
}

private fun sameDay(a: Long, b: Long): Boolean {
    val x = Calendar.getInstance().apply { timeInMillis = a }
    val y = Calendar.getInstance().apply { timeInMillis = b }
    return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
}
