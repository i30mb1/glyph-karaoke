package n7.glyphkaraoke

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import n7.glyph.ui.components.GlyphMatrix
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.ChorusDemo
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.player.Karaoke
import n7.glyphkaraoke.player.KaraokeState
import n7.glyphkaraoke.widget.LineAt
import n7.glyphkaraoke.widget.LineWidget
import n7.glyphkaraoke.widget.MatrixWidget

/** One clock for the small lyric display and the widget samples, stopped off screen. */
@Composable
internal fun homeClock(): State<Long> {
    val owner = LocalLifecycleOwner.current
    return produceState(SystemClock.elapsedRealtime(), owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = SystemClock.elapsedRealtime()
                delay(100)
            }
        }
    }
}

internal class DemoPlaylist(words: List<String>, show: n7.glyphkaraoke.game.ShowOptions? = null) {
    private val songs = words.map { ChorusDemo(it, show) }

    fun frame(time: Long) = songs[index(time)].frame(time)

    fun skip(time: Long, direction: Int): Long =
        Math.floorMod(index(time) + direction, songs.size) * ChorusDemo.LENGTH

    private fun index(time: Long) = ((time / ChorusDemo.LENGTH) % songs.size).toInt()
}

@Composable
internal fun rememberDemo(): DemoPlaylist? {
    val words = stringArrayResource(R.array.demo_words).toList()
    return produceState<DemoPlaylist?>(null, words) {
        value = withContext(Dispatchers.Default) { DemoPlaylist(words) }
    }.value
}

@Composable
internal fun DemoStage(demo: DemoPlaylist?) {
    var visible by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().onVisibilityChanged(minFractionVisible = 0.01f) { visible = it },
        horizontalAlignment = Alignment.CenterHorizontally) {
        val owner = LocalLifecycleOwner.current
        // turning or unfolding the phone goes on with the same story, paused if it was
        var time by rememberSaveable { mutableLongStateOf(0L) }
        var playing by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(owner, demo, playing, visible) {
            if (demo == null || !playing || !visible) return@LaunchedEffect
            owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var last = SystemClock.elapsedRealtime()
                while (true) {
                    delay(50)
                    val now = SystemClock.elapsedRealtime()
                    time += now - last
                    last = now
                }
            }
        }
        val action = stringResource(if (playing) R.string.control_pause else R.string.control_play)
        val toggle = { playing = !playing }
        GlyphMatrix(demo?.let { cells(it.frame(time)) }.orEmpty(),
            Modifier.size(208.dp).clickable(role = Role.Button, onClickLabel = action, onClick = toggle))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(enabled = demo != null, onClick = { time = demo?.skip(time, -1) ?: time }) {
                Icon(painterResource(R.drawable.ic_prev), stringResource(R.string.demo_previous),
                    Modifier.size(18.dp), tint = N7Colors.Ink)
            }
            Row(Modifier.clickable(role = Role.Button, onClickLabel = action, onClick = toggle)
                .heightIn(min = 48.dp).padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SampleIcon(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
                Text(stringResource(R.string.demo_label), style = N7Type.Label, color = N7Colors.InkMuted)
            }
            IconButton(enabled = demo != null, onClick = { time = demo?.skip(time, 1) ?: time }) {
                Icon(painterResource(R.drawable.ic_next), stringResource(R.string.demo_next),
                    Modifier.size(18.dp), tint = N7Colors.Ink)
            }
        }
    }
}

private val KaraokeState.currentLyrics: Lyrics?
    get() = lyrics.takeIf { playback != null && playback.track.key == lyricsFor?.key }

private fun KaraokeState.lineAt(now: Long, engine: KaraokeEngine): LineAt? {
    val lines = (currentLyrics as? Lyrics.Synced)?.lines ?: return null
    val position = playback?.positionAt(now) ?: return null
    return LineAt.of(lines, position - engine.offsetMs + LEAD_MS)
}

@Composable
internal fun HomeLyrics(engine: KaraokeEngine, clock: State<Long>) {
    val state by Karaoke.state.collectAsState()
    // held as in the song's card: a player drops its session for a moment between songs
    val track = heldFor(state.playback, 1500)?.track
    val lyrics = state.currentLyrics
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        LyricsActions(track, lyrics)
        // also while the words are looked for or there are none: the player's buttons below stay where they are
        if (track != null) LiveLines(state, engine, clock)
    }
}

@Composable
private fun LiveLines(state: KaraokeState, engine: KaraokeEngine, clock: State<Long>) {
    val line = state.lineAt(clock.value, engine)
    val text = line?.text.orEmpty()
    key(state.playback?.track?.key, text) {
        // Room for two lines at any font size. During an instrumental the next cue stays visible.
        val room = with(LocalDensity.current) { (N7Type.Title.lineHeight * 2).toDp() }
        Box(Modifier.fillMaxWidth().heightIn(min = room), contentAlignment = Alignment.Center) {
            if (line == null || text.isEmpty()) Text("♪", style = N7Type.Title, color = N7Colors.InkMuted)
            else SungLine(text, line.sung, TextAlign.Center, N7Type.Title, 2)
        }
    }
    Text(line?.next.orEmpty(), style = N7Type.BodyS, color = N7Colors.InkMuted, maxLines = 1,
        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

/** These miniature views are read-only. They never create a second player or drive the engine. */
@Composable
internal fun WidgetSample(kind: Class<*>, engine: KaraokeEngine, access: Boolean, demo: DemoPlaylist?, clock: State<Long>) {
    val state by Karaoke.state.collectAsState()
    val playback = state.playback.takeIf { access }
    // The scrolling column keeps the sample composed below the fold. Only subscribe
    // to the clock when it is on screen, preserving its layout while scrolled away.
    var visible by remember { mutableStateOf(false) }
    val now = if (visible) clock.value else SystemClock.elapsedRealtime()
    val line = if (playback == null) null else state.lineAt(now, engine)
    val current = when {
        playback == null -> stringResource(R.string.widget_preview_line)
        line == null -> playback.track.title
        line.text.isEmpty() -> "♪"
        else -> line.text
    }
    val next = if (playback == null) stringResource(R.string.widget_preview_next) else line?.next.orEmpty()
    val matrix = kind == MatrixWidget::class.java
    val words = kind == LineWidget::class.java
    Row(Modifier.fillMaxWidth().heightIn(min = 112.dp).onVisibilityChanged(minFractionVisible = 0.01f) { visible = it }
        .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (!words) {
            val frame = if (playback == null) demo?.frame(now) else engine.previewFrame()
            GlyphMatrix(frame?.let(::cells).orEmpty(), Modifier.size(if (matrix) 96.dp else 80.dp), glow = false)
        }
        if (!matrix) {
            Column(Modifier.weight(1f).padding(start = if (words) 0.dp else 10.dp)) {
                if (!words) Text(playback?.track?.artist ?: stringResource(R.string.widget_preview_head),
                    style = N7Type.Caption, color = N7Colors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sung = if (playback == null) ((now % 3000) * current.length / 2500).toInt() else line?.sung ?: current.length
                key(current) { SungLine(current, sung.coerceIn(0, current.length), TextAlign.Start, N7Type.BodyS, 2) }
                if (!words) {
                    Text(next, style = N7Type.Caption, color = N7Colors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 6.dp)) {
                        SampleIcon(R.drawable.ic_prev)
                        SampleIcon(if (playback?.playing == false) R.drawable.ic_play else R.drawable.ic_pause)
                        SampleIcon(R.drawable.ic_next)
                    }
                }
            }
            if (words) SampleIcon(if (playback?.playing == false) R.drawable.ic_play else R.drawable.ic_pause)
        }
    }
}

@Composable
private fun SampleIcon(icon: Int) = Icon(painterResource(icon), null, Modifier.size(16.dp), tint = N7Colors.Ink)
