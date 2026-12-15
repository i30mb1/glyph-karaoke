package n7.glyphkaraoke

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import n7.glyphkaraoke.widget.KaraokeWidget
import n7.glyphkaraoke.widget.LineWidget
import n7.glyphkaraoke.widget.MatrixWidget
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings as SystemSettings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import n7.glyphkaraoke.player.Playback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.collectAsState
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import n7.glyph.ui.components.DotHeadline
import n7.glyph.ui.components.N7Button
import n7.glyph.ui.components.N7ButtonVariant
import n7.glyph.ui.components.N7Card
import n7.glyph.ui.components.N7Divider
import n7.glyph.ui.components.SectionLabel
import n7.glyph.ui.components.SignatureLabel
import n7.glyph.ui.family.MoreFromN7
import n7.glyph.ui.support.SupporterCorner
import n7.glyph.ui.support.SupporterDialog
import n7.glyph.ui.support.rememberSupporter
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7GlyphTheme
import n7.glyph.ui.theme.N7Type
import n7.glyph.ui.toy.ToyStage
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.beat.BeatListener
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.Karaoke
import n7.glyphkaraoke.player.NowPlaying
import n7.glyphkaraoke.widget.WidgetDriver

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // The screen is always black: white status and navigation bar icons, also when the phone is in light theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val toyOpened = getSharedPreferences(UI_PREFS, MODE_PRIVATE).getBoolean(KEY_TOY_OPENED, false)
        setContent {
            N7GlyphTheme {
                MainScreen(toyOpenedBefore = toyOpened, onOpenGlyphToys = ::openGlyphToys, onOpenAccess = ::openAccess)
            }
        }
    }

    // the app covers the home screen: the widget waits instead of drawing for nobody on the main thread
    override fun onStart() {
        super.onStart()
        WidgetDriver.coveredBy(this, true)
    }

    override fun onStop() {
        super.onStop()
        WidgetDriver.coveredBy(this, false)
    }

    private fun openGlyphToys() {
        getSharedPreferences(UI_PREFS, MODE_PRIVATE).edit { putBoolean(KEY_TOY_OPENED, true) }
        val intent = Intent().apply {
            component = ComponentName("com.nothing.thirdparty", "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity")
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Older system versions have no Glyph Toys manager
        }
    }

    /** Straight to this app's switch where the system has it, else the list of all listeners. */
    private fun openAccess() {
        val detail = Intent(SystemSettings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(SystemSettings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(this, n7.glyphkaraoke.player.MediaListener::class.java).flattenToString())
        try {
            startActivity(detail)
        } catch (_: Exception) {
            try { startActivity(Intent(SystemSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) {}
        }
    }
}

private const val UI_PREFS = "ui"

/** The live toy on the main screen. */
private val STAGE_SIZE = 224.dp
private const val KEY_TOY_OPENED = "toy_opened"

@Composable
private fun MainScreen(toyOpenedBefore: Boolean, onOpenGlyphToys: () -> Unit, onOpenAccess: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var toyOpened by rememberSaveable { mutableStateOf(toyOpenedBefore) }
    // the Glyph toy only on a Nothing phone; the widget everywhere
    val glyph = remember { context.packageManager.hasSystemFeature("com.nothing.feature") }
    val widgets = remember { android.appwidget.AppWidgetManager.getInstance(context) }
    // the kinds of widget already on the home screen: their rows say so
    val placedNow = { KaraokeWidget.KINDS.filter { widgets.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }.toSet() }
    var placed by remember { mutableStateOf(placedNow()) }
    var access by remember { mutableStateOf(NowPlaying.hasAccess(context)) }
    val engine = remember { KaraokeEngine(settings.options(), onToggle = NowPlaying::togglePlayPause, build = EngineFeeder.background) }
    val feeder = remember { EngineFeeder(context, engine) }
    // one connection to Play for the coffee button in the corner and for the board of animations
    val supporter = rememberSupporter()
    val perks = listOf(stringResource(R.string.supporter_perk), stringResource(R.string.supporter_perk_finale), stringResource(R.string.supporter_perk_color))
    val owned by supporter.owned.collectAsState()
    val price by supporter.price.collectAsState()
    // the widgets' dot colour, the supporters' (a tap on a colour without the coffee opens the coffee instead)
    var dotColor by rememberSaveable { mutableIntStateOf(settings.dotColor) }
    val colorOpen = settings.colorOpen(owned)
    var askCoffee by rememberSaveable { mutableStateOf(false) }
    if (askCoffee) {
        SupporterDialog(owned = owned, price = price, perks = perks,
            onBuy = { askCoffee = false; (context as? android.app.Activity)?.let(supporter::buy) }, onDismiss = { askCoffee = false })
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> feeder.start()
                Lifecycle.Event.ON_RESUME -> {
                    access = NowPlaying.hasAccess(context); NowPlaying.refresh()
                    placed = placedNow()
                }
                Lifecycle.Event.ON_STOP -> feeder.stop()
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); feeder.stop() }
    }
    // Access can be granted while the screen is open (split screen, adb, a quick settings tile): look again every second.
    LaunchedEffect(Unit) {
        while (true) {
            val now = NowPlaying.hasAccess(context)
            if (now != access) { access = now; NowPlaying.refresh() }
            delay(1000)
        }
    }
    val openGlyphToys = {
        onOpenGlyphToys()
        toyOpened = true
    }

    Surface(modifier = Modifier.fillMaxSize(), color = N7Colors.Ground) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 700.dp // the unfolded Fold is ~790 dp: two columns there
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // The status bar stays outside the scroll, so scrolled cards never run under the clock.
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
                    // The gesture bar is inside it: the content scrolls under it, and the end of the page clears it.
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                    .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = if (wide) 1100.dp else 600.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DotHeadline(lines = listOf("GLYPH", "KARAOKE"), fontSize = 48.sp)
                            Text(stringResource(R.string.tagline), style = N7Type.Body, color = N7Colors.InkMuted)
                        }
                        SupporterCorner(perks = perks, modifier = Modifier.align(Alignment.TopEnd), supporter = supporter)
                    }
                    val left: @Composable ColumnScope.() -> Unit = {
                        if (!access) SetupCard(R.string.access_title, R.string.access_text, R.string.access_button, onOpenAccess)
                        if (glyph && !toyOpened) SetupCard(R.string.setup_title, R.string.setup_text, R.string.setup_button, openGlyphToys)
                        // The toy itself, live: the same engine as on the back, fed by the same player. In the empty corner the
                        // round matrix leaves, a small button opens it on the whole screen.
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(STAGE_SIZE + 36.dp)) {
                                ToyStage(
                                    engine = engine,
                                    holdLabel = null,
                                    matrixSize = STAGE_SIZE,
                                    contentDescription = stringResource(R.string.stage_description),
                                    modifier = Modifier.align(Alignment.Center),
                                )
                                ControlButton(R.drawable.ic_expand, stringResource(R.string.stage_open), size = 40.dp,
                                    modifier = Modifier.align(Alignment.BottomEnd)) {
                                    context.startActivity(Intent(context, StageActivity::class.java))
                                }
                            }
                        }
                        NowPlayingCard(access)
                        CollectionCard { context.startActivity(Intent(context, CollectionActivity::class.java)) }
                    }
                    val right: @Composable ColumnScope.() -> Unit = {
                        if (widgets.isRequestPinAppWidgetSupported) {
                            WidgetsCard(
                                placed = placed,
                                onAdd = { kind -> widgets.requestPinAppWidget(ComponentName(context, kind), null, null) },
                                color = if (colorOpen) dotColor else Settings.DOT_COLORS[0],
                                colorOpen = colorOpen,
                                onColor = { c ->
                                    if (!colorOpen) askCoffee = true
                                    else { dotColor = c; settings.dotColor = c; n7.glyphkaraoke.widget.WidgetDriver.kick(context) }
                                },
                            )
                        }
                        SettingsCard(settings, onChanged = feeder::reloadSettings)
                        if (glyph && toyOpened) {
                            N7Button(
                                text = stringResource(R.string.glyph_toys),
                                variant = N7ButtonVariant.Secondary,
                                onClick = openGlyphToys,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp), content = left)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp), content = right)
                        }
                    } else {
                        left()
                        right()
                    }
                    MoreFromN7(Modifier.fillMaxWidth())
                    SignatureLabel(Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

/** The three widgets, each put on the home screen from here: the launcher asks where. */
@Composable
private fun WidgetsCard(placed: Set<Class<*>>, onAdd: (Class<*>) -> Unit, color: Int, colorOpen: Boolean, onColor: (Int) -> Unit) {
    val kinds = listOf(
        Triple(KaraokeWidget::class.java, R.string.widget_kind_full, R.string.widget_kind_full_text),
        Triple(MatrixWidget::class.java, R.string.widget_kind_matrix, R.string.widget_kind_matrix_text),
        Triple(LineWidget::class.java, R.string.widget_kind_line, R.string.widget_kind_line_text),
    )
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp)) {
            SectionLabel(stringResource(R.string.widgets_title))
            kinds.forEachIndexed { i, (kind, name, text) ->
                if (i > 0) N7Divider()
                val add = stringResource(R.string.widget_add)
                val on = kind in placed
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = add) { onAdd(kind) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WidgetShape(kind, Modifier.size(width = 56.dp, height = 40.dp))
                    Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(name), style = N7Type.BodyS, color = N7Colors.Ink)
                        Text(stringResource(if (on) R.string.widget_placed else text), style = N7Type.Caption, color = N7Colors.InkSubtle,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier.padding(start = 12.dp).size(36.dp).clip(CircleShape).border(1.dp, N7Colors.ControlBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = N7Colors.Ink, modifier = Modifier.size(20.dp))
                    }
                }
            }
            N7Divider()
            DotColorRow(color, colorOpen, onColor)
        }
    }
}

/** The supporters' dot colour for the widgets: a row of round swatches; without the coffee they are dim and open it. */
@Composable
private fun DotColorRow(color: Int, open: Boolean, onColor: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.widget_color), style = N7Type.BodyS, color = N7Colors.Ink)
            if (!open) Text(stringResource(R.string.widget_color_locked), style = N7Type.Caption, color = N7Colors.InkSubtle)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val label = stringResource(R.string.widget_color)
            Settings.DOT_COLORS.forEachIndexed { i, c ->
                val on = c == color
                Box(
                    Modifier.size(32.dp).clip(CircleShape)
                        .border(if (on) 2.dp else 1.dp, if (on) N7Colors.Ink else N7Colors.ControlBorder, CircleShape)
                        .clickable(role = Role.RadioButton) { onColor(c) }
                        .semantics { selected = on; contentDescription = "$label ${i + 1}" }
                        .padding(5.dp).clip(CircleShape)
                        .background(androidx.compose.ui.graphics.Color(c).copy(alpha = if (open || i == 0) 1f else 0.35f)),
                )
            }
        }
    }
}

/** A small drawing of a widget's look: the matrix as a circle, the line as bars, in the widget's proportions. */
@Composable
private fun WidgetShape(kind: Class<*>, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val (w, h) = when (kind) {
            MatrixWidget::class.java -> size.height to size.height
            LineWidget::class.java -> size.width to size.height * 0.5f
            else -> size.width to size.height
        }
        val left = (size.width - w) / 2
        val top = (size.height - h) / 2
        val r = 6.dp.toPx()
        drawRoundRect(N7Colors.ControlBorder, Offset(left, top), Size(w, h), CornerRadius(r), style = Stroke(1.dp.toPx()))
        val pad = 4.dp.toPx()
        val bar = { x: Float, y: Float, len: Float, light: Boolean ->
            drawRoundRect(if (light) N7Colors.Ink else N7Colors.InkSubtle, Offset(x, y), Size(len, 2.5.dp.toPx()), CornerRadius(2.dp.toPx()))
        }
        when (kind) {
            MatrixWidget::class.java -> drawCircle(N7Colors.Ink, (h - 2 * pad) / 2, Offset(left + w / 2, top + h / 2), style = Stroke(1.5.dp.toPx()))
            LineWidget::class.java -> {
                bar(left + 2 * pad, top + h / 2 - 1.25.dp.toPx(), w * 0.42f, true)
                bar(left + 2 * pad + w * 0.45f, top + h / 2 - 1.25.dp.toPx(), w * 0.2f, false)
            }
            else -> {
                val d = h * 0.62f
                drawCircle(N7Colors.Ink, d / 2, Offset(left + pad + d / 2, top + h / 2), style = Stroke(1.5.dp.toPx()))
                val x = left + 2.5f * pad + d
                val room = left + w - pad * 1.5f - x
                bar(x, top + h * 0.36f, room, true)
                bar(x, top + h * 0.58f, room * 0.6f, false)
            }
        }
    }
}

@Composable
private fun SetupCard(title: Int, text: Int, button: Int, onClick: () -> Unit) {
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(title), style = N7Type.Title, color = N7Colors.Ink)
            Text(stringResource(text), style = N7Type.BodyS, color = N7Colors.InkMuted)
            N7Button(text = stringResource(button), onClick = onClick, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun NowPlayingCard(access: Boolean) {
    val state by Karaoke.state.collectAsState()
    // a player switching songs may drop its session for a moment: keep the card as it was, so nothing jumps
    val playback = heldFor(state.playback, 1500)
    val track = playback?.track
    // compact: the song and what is known of its words on the left, the buttons on the right, one row of fixed height
    N7Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when {
                    !access -> Text(stringResource(R.string.now_no_access), style = N7Type.BodyS, color = N7Colors.InkMuted)
                    track == null -> Text(stringResource(R.string.now_nothing), style = N7Type.BodyS, color = N7Colors.InkMuted)
                    else -> {
                        // one line each, whatever the song: the card keeps its height from song to song
                        Text(track.title, style = N7Type.Body, color = N7Colors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val lyrics = if (state.lyricsFor?.key == track.key) state.lyrics else null
                        val status = when (lyrics) {
                            null -> R.string.lyrics_loading
                            is Lyrics.Synced -> if (lyrics.wordSync) R.string.lyrics_words else R.string.lyrics_lines
                            else -> R.string.lyrics_none
                        }
                        val sub = listOf(track.artist, stringResource(status)).filter { it.isNotBlank() }.joinToString(" · ")
                        Text(sub, style = N7Type.BodyS, color = N7Colors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (access && playback != null) PlayerControls(playback, compact = true, modifier = Modifier.padding(start = 12.dp))
        }
    }
}

/** [value], but a null only once it has stayed null for [ms]. */
@Composable
private fun <T : Any> heldFor(value: T?, ms: Long): T? {
    var shown by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value == null) delay(ms)
        shown = value
    }
    return value ?: shown
}

/** Back, play/pause, next for the player that plays. Back in most players first goes to the start of the song. */
@Composable
internal fun PlayerControls(playback: Playback, modifier: Modifier = Modifier, compact: Boolean = false) {
    // loading the next song counts as playing: the button does not blink on every skip
    val playing = playback.playing || playback.starting
    val side = if (compact) 40.dp else 48.dp
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        ControlButton(R.drawable.ic_prev, stringResource(R.string.control_prev), size = side, onClick = NowPlaying::previous)
        ControlButton(
            if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            stringResource(if (playing) R.string.control_pause else R.string.control_play),
            size = if (compact) 48.dp else 64.dp, main = true, onClick = NowPlaying::togglePlayPause,
        )
        ControlButton(R.drawable.ic_next, stringResource(R.string.control_next), size = side, onClick = NowPlaying::next)
    }
}

@Composable
private fun ControlButton(icon: Int, label: String, size: Dp, main: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(size)
            .clip(CircleShape)
            .then(if (main) Modifier.background(N7Colors.Primary) else Modifier.border(1.dp, N7Colors.ControlBorder, CircleShape))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = if (main) N7Colors.OnPrimary else N7Colors.Ink, modifier = Modifier.size(size * 0.45f))
    }
}

@Composable
private fun SettingsCard(settings: Settings, onChanged: () -> Unit) {
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp)) {
            SectionLabel(stringResource(R.string.settings_title))
            BeatRow(settings, onChanged)
        }
    }
}

/** "Move to the beat": asks for the record-audio permission, then shows the tempo it hears while the screen is open. */
@Composable
private fun BeatRow(settings: Settings, onChanged: () -> Unit) {
    val context = LocalContext.current
    var on by rememberSaveable { mutableStateOf(settings.beatSync) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { on = true; settings.beatSync = true; onChanged() }
    }
    val playing = Karaoke.state.collectAsState().value.playback?.playing == true
    val holder = remember { Any() }
    DisposableEffect(on, playing) {
        BeatListener.hold(context, holder, on && playing)
        onDispose { BeatListener.hold(context, holder, false) }
    }
    val beat by BeatListener.state.collectAsState()
    Column(Modifier.fillMaxWidth()) {
        SwitchRow(stringResource(R.string.setting_beat), on) { want ->
            if (want && context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                ask.launch(android.Manifest.permission.RECORD_AUDIO)
            } else { on = want; settings.beatSync = want; onChanged() }
        }
        val b = beat.beat
        val hint = when {
            !on -> stringResource(R.string.beat_hint)
            beat.status == BeatListener.Status.UNAVAILABLE -> stringResource(R.string.beat_unavailable)
            beat.status == BeatListener.Status.NO_PERMISSION -> stringResource(R.string.beat_permission)
            !playing -> stringResource(R.string.beat_play)
            b != null -> stringResource(R.string.beat_heard, b.bpm.roundToInt())
            else -> stringResource(R.string.beat_listening)
        }
        Text(hint, style = N7Type.Caption, color = N7Colors.InkSubtle, modifier = Modifier.padding(bottom = 10.dp))
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = N7Type.BodyS, color = N7Colors.Ink, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = N7Colors.OnPrimary,
                checkedTrackColor = N7Colors.Primary,
                uncheckedThumbColor = N7Colors.InkMuted,
                uncheckedTrackColor = N7Colors.Surface,
                uncheckedBorderColor = N7Colors.ControlBorder,
            ),
        )
    }
}
