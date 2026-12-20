package n7.glyphkaraoke

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7GlyphTheme
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.Karaoke
import n7.glyphkaraoke.player.NowPlaying
import n7.glyphkaraoke.widget.LineAt
import n7.glyphkaraoke.widget.WidgetDriver

/**
 * The toy on the whole screen: the matrix as big as the window allows and the line being sung beside it (side by side when
 * the window is wide, one under the other when tall). For a phone on a stand while music plays: the screen stays on, the
 * system bars hide. A tap shows the player buttons and the close button for a few seconds. Keyboard: space plays and
 * pauses, arrows go back and forward, Esc closes.
 */
class StageActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent { N7GlyphTheme { Stage(onClose = ::finish) } }
    }

    // the stage covers the home screen: the widget waits, as under the main screen
    override fun onStart() {
        super.onStart()
        WidgetDriver.coveredBy(this, true)
    }

    override fun onStop() {
        super.onStop()
        WidgetDriver.coveredBy(this, false)
    }
}

/** The part of the line not sung yet: dimmer than the sung part, still readable from a metre away. */
private val UNSUNG = Color(0xFF6B6B6B)

@Composable
private fun Stage(onClose: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    val engine = remember { KaraokeEngine(settings.options(), onToggle = NowPlaying::togglePlayPause, build = EngineFeeder.background) }
    val feeder = remember { EngineFeeder(context, engine) }
    val colors = remember { settings.colors(n7.glyph.ui.support.Supporter.owned(context)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> feeder.start()
                Lifecycle.Event.ON_STOP -> feeder.stop()
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); feeder.stop() }
    }

    // the buttons show on a tap and hide again by themselves
    var controls by rememberSaveable { mutableStateOf(true) }
    var touched by remember { mutableLongStateOf(0L) }
    LaunchedEffect(controls, touched) { if (controls) { delay(CONTROLS_MS); controls = false } }

    // the line being sung, looked at ten times a second (the matrix runs on its own frames)
    val state by Karaoke.state.collectAsState()
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { now = SystemClock.elapsedRealtime(); delay(100) } }
    val playback = state.playback
    val track = playback?.track
    val lyrics = if (track != null && state.lyricsFor?.key == track.key) state.lyrics else null
    var quiz by rememberSaveable { mutableStateOf(false) }
    val line = (lyrics as? Lyrics.Synced)?.let { LineAt.of(it.lines, (playback?.positionAt(now) ?: 0.0) - engine.offsetMs + LEAD_MS) }
    val access = NowPlaying.hasAccess(context)

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(
        Modifier.fillMaxSize()
            .background(N7Colors.Ground)
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.Spacebar, Key.MediaPlayPause, Key.Enter -> NowPlaying.togglePlayPause()
                    Key.DirectionRight, Key.MediaNext -> NowPlaying.next()
                    Key.DirectionLeft, Key.MediaPrevious -> NowPlaying.previous()
                    Key.Escape -> onClose()
                    else -> return@onPreviewKeyEvent false
                }
                true
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                controls = !controls
                touched = SystemClock.elapsedRealtime()
            }
            .windowInsetsPadding(WindowInsets.displayCutout),
    ) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        // wide: the matrix on the left, the words on the right, the buttons under the words, clear of the matrix
        val side = maxWidth > maxHeight * 1.15f
        val w = maxWidth
        val h = maxHeight
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            val description = stringResource(R.string.stage_description)
            if (side) {
                val matrix = minOf(h - 48.dp, w * 0.55f)
                Row(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColorStage(engine = engine, colors = colors, matrixSize = matrix, contentDescription = description)
                    Words(access, track, lyrics, line, quiz, center = false, modifier = Modifier.widthIn(max = 560.dp))
                }
            } else {
                val matrix = minOf(w - 48.dp, h * 0.6f)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    ColorStage(engine = engine, colors = colors, matrixSize = matrix, contentDescription = description)
                    Words(access, track, lyrics, line, quiz, center = true, modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth())
                }
            }
        }
        if (line != null && settings.showEnabled) {
            AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopStart).padding(16.dp)) {
                Text(stringResource(if (quiz) R.string.guess_off else R.string.guess_on),
                    style = N7Type.BodyS, color = if (quiz) N7Colors.OnPrimary else N7Colors.Ink,
                    modifier = Modifier.widthIn(max = 220.dp).clip(CircleShape)
                        .background(if (quiz) N7Colors.Primary else N7Colors.SurfaceRaised)
                        .clickable(role = Role.Button) { quiz = !quiz; touched++ }
                        .padding(horizontal = 16.dp, vertical = 13.dp))
            }
        }
        AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
            CloseButton(onClose)
        }
        if (playback != null) {
            AnimatedVisibility(
                controls, enter = fadeIn(), exit = fadeOut(),
                modifier = Modifier.align(if (side) Alignment.BottomEnd else Alignment.BottomCenter).padding(bottom = 24.dp, end = if (side) 40.dp else 0.dp),
            ) {
                PlayerControls(playback)
            }
        }
      }
    }
}

/**
 * The song and the line being sung, in boxes of fixed height so the matrix never moves when a line is longer or shorter.
 * A new line rises into place while the sung one goes up and fades; the light runs along the line smoothly, letter by
 * letter, between the word times; the next line fades in under it.
 */
@Composable
private fun Words(access: Boolean, track: TrackInfo?, lyrics: Lyrics?, line: LineAt?, quiz: Boolean, center: Boolean, modifier: Modifier) {
    val align = if (center) TextAlign.Center else TextAlign.Start
    val density = LocalDensity.current
    val lineHeight = with(density) { (MAIN.lineHeight * MAIN_LINES).toDp() }
    val nextHeight = with(density) { (N7Type.Body.lineHeight * NEXT_LINES).toDp() }
    val box = if (center) Alignment.TopCenter else Alignment.TopStart
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        val head = track?.let { listOf(it.artist, it.title).filter { s -> s.isNotBlank() }.joinToString(" — ") }.orEmpty()
        Text(head, style = N7Type.BodyS, color = N7Colors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align,
            modifier = Modifier.fillMaxWidth())
        // what the big line shows: a status while there are no words, else the line itself
        val status = when {
            !access -> stringResource(R.string.widget_no_access)
            track == null -> stringResource(R.string.widget_nothing)
            lyrics == null -> stringResource(R.string.widget_loading)
            line == null -> stringResource(R.string.widget_no_words)
            line.text.isEmpty() -> "♪"
            else -> null
        }
        val visible = remember(line, quiz) { if (quiz) line?.challenge() else line }
        val shown = status?.let { Shown(it, isLine = false) } ?: Shown(line!!.text, isLine = true)
        AnimatedContent(
            targetState = shown,
            transitionSpec = {
                // the sung line is mostly gone before the new one shows: they never sit on top of each other
                (slideInVertically(tween(ENTER_MS, delayMillis = ENTER_DELAY_MS, easing = FastOutSlowInEasing)) { it / 3 } +
                    fadeIn(tween(ENTER_MS, delayMillis = ENTER_DELAY_MS)))
                    .togetherWith(slideOutVertically(tween(LEAVE_MS, easing = FastOutLinearInEasing)) { -it / 3 } + fadeOut(tween(LEAVE_MS)))
            },
            contentAlignment = box,
            label = "line",
            modifier = Modifier.fillMaxWidth().height(lineHeight),
        ) { s ->
            when {
                !s.isLine -> Text(s.text, style = MAIN, color = N7Colors.InkMuted, maxLines = MAIN_LINES, overflow = TextOverflow.Ellipsis,
                    textAlign = align, modifier = Modifier.fillMaxWidth())
                // the line leaving was sung to the end
                line?.text == s.text -> SungLine(visible!!.text, line.sung, align)
                else -> SungLine(s.text, s.text.length, align)
            }
        }
        AnimatedContent(
            targetState = visible?.next.orEmpty(),
            transitionSpec = { fadeIn(tween(ENTER_MS, delayMillis = LEAVE_MS / 2)).togetherWith(fadeOut(tween(LEAVE_MS))) },
            contentAlignment = box,
            label = "next",
            modifier = Modifier.fillMaxWidth().height(nextHeight),
        ) { next ->
            Text(next, style = N7Type.Body, color = UNSUNG, maxLines = NEXT_LINES, overflow = TextOverflow.Ellipsis, textAlign = align,
                modifier = Modifier.fillMaxWidth())
        }
    }
}

/** The big line's content: a line of the song, or a status ("Looking for the words…"). */
private data class Shown(val text: String, val isLine: Boolean)

/** A line lit up to [sung] characters: the light glides there from where it was, the letter at its edge half lit. */
@Composable
internal fun SungLine(text: String, sung: Int, align: TextAlign, style: androidx.compose.ui.text.TextStyle = MAIN,
    maxLines: Int = MAIN_LINES) {
    val lit by animateFloatAsState(sung.toFloat(), tween(SWEEP_MS, easing = LinearEasing), label = "sung")
    val n = lit.toInt().coerceIn(0, text.length)
    val edge = (lit - n).coerceIn(0f, 1f)
    val s = buildAnnotatedString {
        withStyle(SpanStyle(color = N7Colors.Ink)) { append(text.substring(0, n)) }
        if (n < text.length) {
            withStyle(SpanStyle(color = lerp(UNSUNG, N7Colors.Ink, edge))) { append(text[n]) }
            withStyle(SpanStyle(color = UNSUNG)) { append(text.substring(n + 1)) }
        }
    }
    Text(s, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align, modifier = Modifier.fillMaxWidth())
}

private val MAIN = N7Type.Headline.copy(fontSize = 30.sp, lineHeight = 38.sp)
private const val MAIN_LINES = 3
private const val NEXT_LINES = 2
private const val ENTER_MS = 240
private const val ENTER_DELAY_MS = 100
private const val LEAVE_MS = 160

/** The light and a new line set off this much before their time: they take it to arrive, and were late for the voice (16.12.2026). */
internal const val LEAD_MS = 200

/** How long the light takes to reach a word just started: about a short word sung. */
private const val SWEEP_MS = 160

@Composable
private fun CloseButton(onClose: () -> Unit) {
    val label = stringResource(R.string.stage_close)
    Box(
        Modifier.size(48.dp)
            .clip(CircleShape)
            .border(1.dp, N7Colors.ControlBorder, CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClose)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Close, contentDescription = null, tint = N7Colors.Ink, modifier = Modifier.size(24.dp))
    }
}

private const val CONTROLS_MS = 3500L
