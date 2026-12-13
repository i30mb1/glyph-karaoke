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
import androidx.compose.foundation.clickable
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
import n7.glyph.ui.components.N7Stepper
import n7.glyph.ui.components.SectionLabel
import n7.glyph.ui.components.SignatureLabel
import n7.glyph.ui.family.MoreFromN7
import n7.glyph.ui.support.SupporterCorner
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7GlyphTheme
import n7.glyph.ui.theme.N7Type
import n7.glyph.ui.toy.ToyStage
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.LongWords
import n7.glyphkaraoke.beat.BeatListener
import n7.glyphkaraoke.lyrics.LocalLyrics
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.Karaoke
import n7.glyphkaraoke.player.NowPlaying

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
    val engine = remember { KaraokeEngine(settings.options(), onToggle = NowPlaying::togglePlayPause) }
    val feeder = remember { EngineFeeder(context, engine) }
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
                        SupporterCorner(perks = listOf(stringResource(R.string.supporter_perk)), modifier = Modifier.align(Alignment.TopEnd))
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
                            holdLabel = stringResource(R.string.stage_hold),
                            contentDescription = stringResource(R.string.stage_description),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        NowPlayingCard(access, settings, onOffsetChanged = feeder::reloadSettings)
                    }
                    val right: @Composable ColumnScope.() -> Unit = {
                        SettingsCard(settings, onChanged = feeder::reloadSettings)
                        HowCard(glyph)
                        Text(stringResource(R.string.lyrics_credit), style = N7Type.Caption, color = N7Colors.InkSubtle)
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
private fun NowPlayingCard(access: Boolean, settings: Settings, onOffsetChanged: () -> Unit) {
    val state by Karaoke.state.collectAsState()
    val track = state.playback?.track
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(stringResource(R.string.now_title))
            when {
                !access -> Text(stringResource(R.string.now_no_access), style = N7Type.BodyS, color = N7Colors.InkMuted)
                track == null -> Text(stringResource(R.string.now_nothing), style = N7Type.BodyS, color = N7Colors.InkMuted)
                else -> {
                    Text(track.title, style = N7Type.Title, color = N7Colors.Ink)
                    if (track.artist.isNotBlank()) Text(track.artist, style = N7Type.BodyS, color = N7Colors.InkMuted)
                    val status = when (val l = if (state.lyricsFor?.key == track.key) state.lyrics else null) {
                        null -> R.string.lyrics_loading
                        is Lyrics.Synced -> when {
                            l.source == Lyrics.Source.FILE -> R.string.lyrics_file
                            l.wordSync -> R.string.lyrics_words
                            else -> R.string.lyrics_lines
                        }
                        else -> R.string.lyrics_none
                    }
                    Text(stringResource(status), style = N7Type.Caption, color = N7Colors.InkSubtle)
                    var offset by remember(track.key) { mutableIntStateOf(settings.offset(track.key)) }
                    N7Divider()
                    N7Stepper(
                        label = stringResource(R.string.offset_label),
                        value = stringResource(R.string.offset_value, offset),
                        onDecrease = { offset -= 50; settings.setOffset(track.key, offset); onOffsetChanged() },
                        onIncrease = { offset += 50; settings.setOffset(track.key, offset); onOffsetChanged() },
                        canDecrease = offset > -2000,
                        canIncrease = offset < 2000,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(settings: Settings, onChanged: () -> Unit) {
    var fx by rememberSaveable { mutableStateOf(settings.fx) }
    var bt by rememberSaveable { mutableStateOf(settings.bluetoothDelay) }
    var long by rememberSaveable { mutableStateOf(settings.longWords) }
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp)) {
            SectionLabel(stringResource(R.string.settings_title))
            SwitchRow(stringResource(R.string.setting_fx), fx) { fx = it; settings.fx = it; onChanged() }
            N7Divider()
            BeatRow(settings, onChanged)
            N7Divider()
            SwitchRow(stringResource(R.string.setting_bt), bt) { bt = it; settings.bluetoothDelay = it; onChanged() }
            N7Divider()
            val order = listOf(LongWords.MIX, LongWords.MARQUEE, LongWords.CHUNKS)
            val name = when (long) {
                LongWords.MARQUEE -> R.string.long_marquee
                LongWords.CHUNKS -> R.string.long_chunks
                else -> R.string.long_mix
            }
            MusicFolderRow()
            N7Divider()
            Row(
                Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) {
                        long = order[(order.indexOf(long).coerceAtLeast(0) + 1) % order.size]
                        settings.longWords = long
                        onChanged()
                    }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.setting_long), style = N7Type.BodyS, color = N7Colors.Ink, modifier = Modifier.weight(1f))
                Text(stringResource(name), style = N7Type.BodyS, color = N7Colors.InkMuted)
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

/** The music folder for songs LRCLIB does not know: .lrc files and words inside MP3/FLAC. */
@Composable
private fun MusicFolderRow() {
    val context = LocalContext.current
    val local = remember { LocalLyrics(context) }
    var name by remember { mutableStateOf(local.folderName()) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            local.choose(uri)
            name = local.folderName()
            Karaoke.retry()
        }
    }
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { pick.launch(null) }.padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.setting_folder), style = N7Type.BodyS, color = N7Colors.Ink, modifier = Modifier.weight(1f))
            Text(name ?: stringResource(R.string.folder_choose), style = N7Type.BodyS, color = N7Colors.InkMuted)
        }
        Text(stringResource(R.string.folder_hint), style = N7Type.Caption, color = N7Colors.InkSubtle)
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

@Composable
private fun HowCard(glyph: Boolean) {
    N7Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.how_title))
            if (glyph) {
                Step("1", stringResource(R.string.how_1))
                Step("2", stringResource(R.string.how_2))
                Step("3", stringResource(R.string.how_3))
            } else {
                Step("1", stringResource(R.string.how_widget_1))
                Step("2", stringResource(R.string.how_widget_2))
                Step("3", stringResource(R.string.how_widget_3))
            }
        }
    }
}

@Composable
private fun Step(number: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(number, style = N7Type.BodyS.copy(fontFamily = N7Type.Label.fontFamily), color = N7Colors.InkSubtle)
        Text(text, style = N7Type.BodyS, color = N7Colors.InkMuted)
    }
}
