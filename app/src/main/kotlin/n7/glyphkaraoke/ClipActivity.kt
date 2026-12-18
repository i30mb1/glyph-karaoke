package n7.glyphkaraoke

import android.content.ClipData
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.delay
import n7.glyph.ui.components.N7Button
import n7.glyph.ui.components.N7ButtonVariant
import n7.glyph.ui.support.Supporter
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7GlyphTheme
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.clip.ClipLayout
import n7.glyphkaraoke.clip.ClipModel
import n7.glyphkaraoke.clip.ClipSong
import n7.glyphkaraoke.game.Grid
import n7.glyphkaraoke.widget.WidgetDriver

/**
 * Fifteen seconds of the playing song as a video to share (owner, 13.12.2026 and 18.12.2026): a silent MP4 drawn by the toy's own
 * engine. Opens on the place worth showing (the chorus); the slider moves it from line to line, the picture runs round as it
 * will be. The sound is not the app's to give: the screen says from which second to add the song in TikTok or Reels.
 */
class ClipActivity : ComponentActivity() {
    private val model: ClipModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { N7GlyphTheme { ClipScreen(model, onBack = ::finish, onShare = ::share) } }
    }

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.clips", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, null))
    }

    // like the other screens: the widget waits behind it
    override fun onStart() {
        super.onStart()
        WidgetDriver.coveredBy(this, true)
    }

    override fun onStop() {
        super.onStop()
        WidgetDriver.coveredBy(this, false)
    }
}

@Composable
private fun ClipScreen(model: ClipModel, onBack: () -> Unit, onShare: (File) -> Unit) {
    val song by model.song.collectAsState()
    val ready by model.ready.collectAsState()
    LaunchedEffect(ready) { ready?.let { model.shared(); onShare(it) } }
    Surface(Modifier.fillMaxSize(), color = N7Colors.Ground) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            val side = maxWidth >= 600.dp || maxWidth > maxHeight
            val room = maxHeight
            val s = song
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Header(onBack)
                when {
                    s == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.clip_waiting), style = N7Type.Body, color = N7Colors.InkMuted)
                    }
                    side -> Row(
                        Modifier.widthIn(max = 1000.dp).fillMaxSize().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Preview(s, model, Modifier.height(minOf(room - 92.dp, 760.dp)))
                        Column(Modifier.weight(1f, fill = false).widthIn(max = 480.dp).verticalScroll(rememberScrollState())) { Controls(s, model) }
                    }
                    else -> Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Preview(s, model, Modifier.height((room - 400.dp).coerceIn(280.dp, 760.dp)))
                        Column(Modifier.widthIn(max = 480.dp)) { Controls(s, model) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    val back = stringResource(R.string.collection_back)
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).border(1.dp, N7Colors.ControlBorder, CircleShape)
                .clickable(role = Role.Button, onClickLabel = back, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = back, tint = N7Colors.Ink, modifier = Modifier.size(22.dp))
        }
        Text(stringResource(R.string.clip_title), style = N7Type.Title, color = N7Colors.Ink, modifier = Modifier.padding(start = 14.dp))
    }
}

@Composable
private fun startOf(song: ClipSong, model: ClipModel): Long {
    val want by model.want.collectAsState()
    return want?.let(song::start) ?: song.best
}

/** The clip as it will be, round and round. */
@Composable
private fun Preview(song: ClipSong, model: ClipModel, modifier: Modifier) {
    val context = LocalContext.current
    val start = startOf(song, model)
    val colored = remember { Settings(context).colors(Supporter.owned(context)) }
    val still = remember(song) { song.still.asImageBitmap() }
    val layout = remember(song) { ClipLayout(song.still.width) }
    val colors = remember { IntArray(625) }
    val frame = remember { FloatArray(625) }
    val drawn = remember { mutableIntStateOf(0) }
    LaunchedEffect(song, start) {
        val play = song.play(start)
        val from = withFrameNanos { it }
        while (true) {
            val t = (withFrameNanos { it } - from) / 1e6
            play.at(t % song.lengthMs, colors).copyInto(frame)
            drawn.intValue++
            delay(20) // about as many frames a second as the video has
        }
    }
    val description = stringResource(R.string.clip_preview)
    val shape = RoundedCornerShape(20.dp)
    Canvas(
        modifier.aspectRatio(9f / 16f, matchHeightConstraintsFirst = true).clip(shape).border(1.dp, N7Colors.ControlBorder, shape)
            .semantics { contentDescription = description },
    ) {
        drawn.intValue // a new frame draws again
        drawImage(still, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium)
        val k = size.width / layout.w
        for (i in 0 until 625) {
            val v = frame[i].coerceIn(0f, 1f)
            if (v < 0.02f || !Grid.VIS[i]) continue
            val at = Offset((layout.left + (i % 25 + 0.5f) * layout.unit) * k, (layout.top + (i / 25 + 0.5f) * layout.unit) * k)
            val color = if (colored) Color(0xFF000000.toInt() or colors[i]) else Color.White
            drawCircle(color, layout.unit * 0.46f * k, at, alpha = v * 0.12f)
            drawCircle(color, layout.dot / 2 * k, at, alpha = v)
        }
    }
}

@Composable
private fun Controls(song: ClipSong, model: ClipModel) {
    val start = startOf(song, model)
    val want by model.want.collectAsState()
    val progress by model.progress.collectAsState()
    val failed by model.failed.collectAsState()
    val making = progress != null
    val from = clock(start)
    val label = stringResource(R.string.clip_from, from)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("$from – ${clock(start + song.lengthMs)}", style = N7Type.Title, color = N7Colors.Ink)
        // always two lines high, so the slider stays under the finger
        Text(song.line(start) ?: "♪", style = N7Type.BodyS, color = N7Colors.InkMuted, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (song.last > 0) {
            Slider(
                value = (want ?: song.best).toFloat().coerceIn(0f, song.last.toFloat()),
                onValueChange = { model.place(it.toLong()) },
                valueRange = 0f..song.last.toFloat(),
                enabled = !making,
                colors = SliderDefaults.colors(thumbColor = N7Colors.Primary, activeTrackColor = N7Colors.Primary, inactiveTrackColor = N7Colors.ControlBorder),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label; stateDescription = from },
            )
        }
        N7Button(
            text = progress?.let { stringResource(R.string.clip_making, (it * 100).toInt()) } ?: stringResource(R.string.clip_share),
            onClick = { model.make(start) },
            enabled = !making,
            modifier = Modifier.fillMaxWidth(),
        )
        // one or the other, in the same place
        N7Button(
            text = stringResource(if (making) R.string.clip_cancel else R.string.clip_best),
            onClick = { if (making) model.cancel() else model.place(null) },
            enabled = making || start != song.best,
            variant = N7ButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (failed) stringResource(R.string.clip_failed) else stringResource(R.string.clip_sound, from),
            style = N7Type.BodyS, color = N7Colors.InkSubtle, minLines = 2,
        )
    }
}

private fun clock(ms: Long): String = "%d:%02d".format(ms / 60_000, ms / 1000 % 60)
