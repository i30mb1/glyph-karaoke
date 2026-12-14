package n7.glyphkaraoke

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import n7.glyph.ui.support.rememberSupporter
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7GlyphTheme
import n7.glyph.ui.theme.N7Type
import n7.glyph.ui.toy.ToyStage
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.beat.BeatListener
import n7.glyphkaraoke.lyrics.LocalLyrics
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
private const val KEY_TOY_OPENED = "toy_opened"

@Composable
private fun MainScreen(toyOpenedBefore: Boolean, onOpenGlyphToys: () -> Unit, onOpenAccess: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var toyOpened by rememberSaveable { mutableStateOf(toyOpenedBefore) }
    // the Glyph toy only on a Nothing phone; the widget everywhere
    val glyph = remember { context.packageManager.hasSystemFeature("com.nothing.feature") }
    val widgets = remember { android.appwidget.AppWidgetManager.getInstance(context) }
    val widgetName = android.content.ComponentName(context, n7.glyphkaraoke.widget.KaraokeWidget::class.java)
    var hasWidget by remember { mutableStateOf(widgets.getAppWidgetIds(widgetName).isNotEmpty()) }
    var access by remember { mutableStateOf(NowPlaying.hasAccess(context)) }
    val engine = remember { KaraokeEngine(settings.options(), onToggle = NowPlaying::togglePlayPause, build = EngineFeeder.background) }
    val feeder = remember { EngineFeeder(context, engine) }
    // one connection to Play for the coffee button in the corner and for the board of animations
    val supporter = rememberSupporter()
    val perks = listOf(stringResource(R.string.supporter_perk))
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> feeder.start()
                Lifecycle.Event.ON_RESUME -> {
                    access = NowPlaying.hasAccess(context); NowPlaying.refresh()
                    hasWidget = widgets.getAppWidgetIds(widgetName).isNotEmpty()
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
                        if (!hasWidget && widgets.isRequestPinAppWidgetSupported) {
                            SetupCard(R.string.widget_card_title, R.string.widget_card_text, R.string.widget_card_button) {
                                widgets.requestPinAppWidget(widgetName, null, null)
                            }
                        }
                        // The toy itself, live: the same engine as on the back, fed by the same player.
                        ToyStage(
                            engine = engine,
                            holdLabel = null,
                            contentDescription = stringResource(R.string.stage_description),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        NowPlayingCard(access)
                    }
                    val right: @Composable ColumnScope.() -> Unit = {
                        SettingsCard(settings, glyph, onChanged = feeder::reloadSettings)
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
                        // the board of pause animations: the whole width under both columns, eight tiles to a row
                        AnimationsBoard(supporter, perks, Modifier.fillMaxWidth())
                    } else {
                        left()
                        AnimationsBoard(supporter, perks, Modifier.fillMaxWidth())
                        right()
                    }
                    MoreFromN7(Modifier.fillMaxWidth())
                    SignatureLabel(Modifier.align(Alignment.CenterHorizontally))
                }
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
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(stringResource(R.string.now_title))
            when {
                !access -> Text(stringResource(R.string.now_no_access), style = N7Type.BodyS, color = N7Colors.InkMuted)
                track == null -> Text(stringResource(R.string.now_nothing), style = N7Type.BodyS, color = N7Colors.InkMuted)
                else -> {
                    // one line each, whatever the song: the card keeps its height from song to song
                    Text(track.title, style = N7Type.Title, color = N7Colors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = N7Type.BodyS, color = N7Colors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val lyrics = if (state.lyricsFor?.key == track.key) state.lyrics else null
                    val status = when (lyrics) {
                        null -> R.string.lyrics_loading
                        is Lyrics.Synced -> when {
                            lyrics.source == Lyrics.Source.FILE -> R.string.lyrics_file
                            lyrics.wordSync -> R.string.lyrics_words
                            else -> R.string.lyrics_lines
                        }
                        else -> R.string.lyrics_none
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(status), style = N7Type.Caption, color = N7Colors.InkSubtle, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        // no words online: the music folder may have them (.lrc files, words inside MP3 and FLAC)
                        if (lyrics != null && lyrics !is Lyrics.Synced) FolderLink()
                    }
                    PlayerControls(playback, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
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
private fun PlayerControls(playback: Playback, modifier: Modifier = Modifier) {
    // loading the next song counts as playing: the button does not blink on every skip
    val playing = playback.playing || playback.starting
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        ControlButton(R.drawable.ic_prev, stringResource(R.string.control_prev), size = 48.dp, onClick = NowPlaying::previous)
        ControlButton(
            if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            stringResource(if (playing) R.string.control_pause else R.string.control_play),
            size = 64.dp, main = true, onClick = NowPlaying::togglePlayPause,
        )
        ControlButton(R.drawable.ic_next, stringResource(R.string.control_next), size = 48.dp, onClick = NowPlaying::next)
    }
}

@Composable
private fun ControlButton(icon: Int, label: String, size: Dp, main: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .then(if (main) Modifier.background(N7Colors.Primary) else Modifier.border(1.dp, N7Colors.ControlBorder, CircleShape))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = if (main) N7Colors.OnPrimary else N7Colors.Ink, modifier = Modifier.size(size * 0.45f))
    }
}

/** For a song without words online: choose the music folder, where .lrc files and the words inside MP3 and FLAC are looked up. */
@Composable
private fun FolderLink() {
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            LocalLyrics(context).choose(uri)
            Karaoke.retry()
        }
    }
    Text(
        stringResource(R.string.folder_link),
        style = N7Type.Caption,
        color = N7Colors.Ink,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { pick.launch(null) }.padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

@Composable
private fun SettingsCard(settings: Settings, glyph: Boolean, onChanged: () -> Unit) {
    var fx by rememberSaveable { mutableStateOf(settings.fx) }
    var bright by rememberSaveable { mutableStateOf(settings.brightness) }
    var night by rememberSaveable { mutableStateOf(settings.nightDim) }
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp)) {
            SectionLabel(stringResource(R.string.settings_title))
            SwitchRow(stringResource(R.string.setting_fx), fx) { fx = it; settings.fx = it; onChanged() }
            N7Divider()
            BeatRow(settings, onChanged)
            if (glyph) {
                // the toy reads these itself once a second: nothing to reload
                N7Divider()
                BrightnessRow(bright) { bright = it; settings.brightness = it }
                SwitchRow(stringResource(R.string.setting_night), night) { night = it; settings.nightDim = it }
                Text(
                    stringResource(R.string.night_hint, Settings.NIGHT_FROM, Settings.NIGHT_TO),
                    style = N7Type.Caption,
                    color = N7Colors.InkSubtle,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
        }
    }
}

/** Brightness of the Glyph Matrix: three steps side by side, the chosen one filled. */
@Composable
private fun BrightnessRow(value: Settings.Brightness, onChange: (Settings.Brightness) -> Unit) {
    val names = mapOf(
        Settings.Brightness.HIGH to R.string.bright_high,
        Settings.Brightness.MEDIUM to R.string.bright_medium,
        Settings.Brightness.LOW to R.string.bright_low,
    )
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        Text(stringResource(R.string.setting_brightness), style = N7Type.BodyS, color = N7Colors.Ink)
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Settings.Brightness.entries.forEach { b ->
                val on = b == value
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(if (on) N7Colors.Primary else N7Colors.Surface)
                        .border(1.dp, if (on) N7Colors.Primary else N7Colors.ControlBorder, CircleShape)
                        .selectable(selected = on, role = Role.RadioButton) { onChange(b) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(names.getValue(b)), style = N7Type.BodyS, color = if (on) N7Colors.OnPrimary else N7Colors.Ink)
                }
            }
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
