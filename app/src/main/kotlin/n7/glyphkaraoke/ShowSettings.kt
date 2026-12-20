package n7.glyphkaraoke

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import n7.glyph.ui.components.GlyphMatrix
import n7.glyph.ui.components.N7Button
import n7.glyph.ui.components.N7ButtonVariant
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.game.*

@Composable
internal fun ShowSettings(settings: Settings, onChanged: () -> Unit) {
    var enabled by remember { mutableStateOf(settings.showEnabled) }
    var open by rememberSaveable { mutableStateOf(false) }
    SwitchRow(stringResource(R.string.show_title), enabled) {
        enabled = it
        settings.showEnabled = it
        onChanged()
    }
    Hint(R.string.show_hint)
    if (!enabled) return
    Action(stringResource(R.string.show_config)) { open = true }
    if (!open) return
    var show by remember { mutableStateOf(settings.show) }
    var demo by rememberSaveable { mutableStateOf(false) }
    fun update(value: ShowOptions) {
        show = value
        settings.show = value
        onChanged()
    }
    Panel(R.string.show_title, { open = false }) {
        Action(stringResource(R.string.show_demo)) { demo = !demo }
        if (demo) {
            val words = stringArrayResource(R.array.show_words).toList() + stringArrayResource(R.array.demo_words)
            val playlist by produceState<DemoPlaylist?>(null, words) {
                value = withContext(Dispatchers.Default) { DemoPlaylist(words, ShowOptions()) }
            }
            DemoStage(playlist)
        }
        SwitchRow(stringResource(R.string.show_party), show.party) { update(show.copy(party = it)) }
        Hint(R.string.party_hint)
        Heading(R.string.guest_title)
        val guests = stringArrayResource(R.array.guests)
        val guest = show.companion
        if (guest != null) ShowPreview(guest.name, 2400) { b, t -> guest.perform(b, t, 2400.0, BeatNow(t / 500, 500.0)) }
        for (row in guests.indices.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in row) {
                    val choice = CompanionKind.entries.getOrNull(i - 1)
                    N7Button(guests[i], modifier = Modifier.weight(1f),
                        variant = if (choice == guest) N7ButtonVariant.Primary else N7ButtonVariant.Secondary,
                        onClick = { update(show.copy(companion = choice)) })
                }
            }
        }
        Dictionary(show.aliases) { update(show.copy(aliases = it)) }
    }
}

@Composable
private fun ColumnScope.Dictionary(aliases: Map<String, Pic>, change: (Map<String, Pic>) -> Unit) {
    var word by rememberSaveable { mutableStateOf("") }
    var pic by rememberSaveable { mutableStateOf(Pic.HEART) }
    var picking by remember { mutableStateOf(false) }
    val key = ShowWords.alias(word)
    Heading(R.string.alias_title)
    Hint(R.string.alias_hint)
    OutlinedTextField(word, { if (it.length <= 32) word = it }, singleLine = true,
        label = { Text(stringResource(R.string.alias_field), color = N7Colors.InkMuted) },
        textStyle = N7Type.Body.copy(color = N7Colors.Ink), modifier = Modifier.fillMaxWidth())
    Box {
        Action(stringResource(R.string.alias_picker) + " · " + stringResource(picName(pic))) { picking = true }
        if (picking) {
            val sorted = Pic.entries.map { it to stringResource(picName(it)) }.sortedBy { it.second }
            DropdownMenu(expanded = true, onDismissRequest = { picking = false },
                containerColor = N7Colors.SurfaceRaised, modifier = Modifier.heightIn(max = 300.dp)) {
                for ((p, label) in sorted) DropdownMenuItem(
                    text = { Text(label, color = N7Colors.Ink) },
                    onClick = { pic = p; picking = false })
            }
        }
    }
    if (key != null) ShowPreview(pic.name, 1750) { b, t -> PicTime.big(pic, b, t, 1750.0, 0) }
    N7Button(stringResource(R.string.alias_save) + " · ${aliases.size}/${ShowWords.LIMIT}",
        enabled = key != null && (key in aliases || aliases.size < ShowWords.LIMIT),
        modifier = Modifier.fillMaxWidth(), onClick = {
            if (key != null) {
                change(aliases + (key to pic))
                word = ""
            }
        })
    for ((name, p) in aliases.toSortedMap()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name + " · " + stringResource(picName(p)), Modifier.weight(1f), color = N7Colors.Ink)
            TextButton(onClick = { change(aliases - name) }) {
                Text(stringResource(R.string.alias_delete), color = N7Colors.InkMuted)
            }
        }
    }
}

@Composable
private fun Panel(title: Int, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(onDismissRequest = close, containerColor = N7Colors.Surface,
        title = { Text(stringResource(title), style = N7Type.Title, color = N7Colors.Ink) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        },
        confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.show_done), color = N7Colors.Ink) } })
}

@Composable
private fun Action(text: String, click: () -> Unit) =
    N7Button(text, variant = N7ButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = click)

@Composable
private fun Heading(label: Int) =
    Text(stringResource(label), style = N7Type.Body, color = N7Colors.Ink, modifier = Modifier.padding(top = 12.dp))

@Composable
private fun Hint(label: Int) =
    Text(stringResource(label), style = N7Type.Caption, color = N7Colors.InkSubtle, modifier = Modifier.padding(bottom = 8.dp))

@Composable
private fun ColumnScope.ShowPreview(key: String, duration: Int, render: (Buf, Double) -> Unit) {
    var elapsed by remember(key) { mutableIntStateOf(0) }
    LaunchedEffect(key) {
        while (true) { delay(50); elapsed = (elapsed + 50) % duration }
    }
    val frame = Buf().also { render(it, elapsed.toDouble()) }
    GlyphMatrix(cells(frame.a), Modifier.size(112.dp).align(Alignment.CenterHorizontally))
}

@Composable
internal fun ShowAwards() {
    val context = LocalContext.current
    val found by PictureBook.discoveries.collectAsState()
    if (found.isEmpty() && !remember(context) { Settings(context).showEnabled }) return
    var open by rememberSaveable { mutableStateOf(false) }
    val total = NEW_PLOTS.size + PAIR_SCENES.size + Secret.entries.size
    Action(stringResource(R.string.show_awards, found.size, total)) { open = true }
    if (!open) return
    val stories = NEW_PLOTS.keys.filter { "story_$it" in found }
    val pairs = PAIR_SCENES.filter { it.id in found }
    val secrets = Secret.entries.filter { "secret_$it" in found }
    val names = stringArrayResource(R.array.secrets)
    val awards = stringArrayResource(R.array.awards)
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    Panel(R.string.show_title, { open = false }) {
        Hint(R.string.show_awards_hint)
        if (found.isNotEmpty()) Hint(R.string.show_replay)
        @Composable fun badge(index: Int, size: Int, max: Int) {
            Text((if (size == max) "★ " else "☆ ") + awards[index] + " · $size/$max",
                style = N7Type.Body, color = N7Colors.Ink, modifier = Modifier.padding(top = 8.dp))
        }
        @Composable fun entry(id: String, label: String, render: (Buf, Double) -> Unit) {
            Text(label, style = N7Type.BodyS, color = N7Colors.InkMuted, modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button) { selected = if (selected == id) null else id }.padding(vertical = 14.dp))
            if (selected == id) ShowPreview(id, 1700, render)
        }
        badge(0, stories.size, NEW_PLOTS.size)
        for (p in stories) entry("story_$p", stringResource(picName(p))) { b, t -> storyEnding(p, b, t, 1700.0) }
        badge(1, pairs.size, PAIR_SCENES.size)
        for (pair in pairs) entry(pair.id, stringResource(picName(pair.subject)) + " + " +
            stringResource(picName(pair.effect))) { b, t -> pair.draw(b, t, 1700.0) }
        badge(2, secrets.size, Secret.entries.size)
        for (s in secrets) entry("secret_$s", names[s.ordinal]) { b, t -> s.draw(b, t / 1700.0) }
    }
}
