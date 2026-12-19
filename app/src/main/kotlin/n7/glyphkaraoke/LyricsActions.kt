package n7.glyphkaraoke

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import n7.glyph.ui.components.N7Button
import n7.glyph.ui.components.N7ButtonVariant
import n7.glyph.ui.theme.N7Colors
import n7.glyph.ui.theme.N7Type
import n7.glyphkaraoke.lyrics.LocalLyrics
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import n7.glyphkaraoke.player.Karaoke

@Composable
internal fun LyricsActions(track: TrackInfo?, lyrics: Lyrics?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by rememberSaveable(track?.key) { mutableStateOf(false) }
    var requested by rememberSaveable { mutableStateOf<String?>(null) }
    var choice by remember(track?.key) { mutableStateOf<LocalLyrics.Choice?>(null) }
    var busy by remember(track?.key) { mutableStateOf(false) }
    val local = (lyrics as? Lyrics.Synced)?.source == Lyrics.Source.LOCAL
    val status = when (lyrics) {
        null -> R.string.lyrics_loading
        is Lyrics.Synced -> if (lyrics.wordSync) R.string.lyrics_words else R.string.lyrics_lines
        Lyrics.Untimed -> R.string.lyrics_untimed
        Lyrics.Unavailable -> R.string.lyrics_unavailable
        Lyrics.NotFound -> R.string.lyrics_none
    }
    fun error(message: Int) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    fun work(action: suspend () -> Unit) {
        busy = true
        scope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error(R.string.file_error) }
            finally { busy = false }
        }
    }
    // Opening Documents can stop the activity and briefly detach the player.
    // Keep the launcher registered and wait for the media session to return.
    // The file stays selected until the dialog is answered: after a turn of the phone it is read again and the dialog comes back.
    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selected = uri
        if (uri == null) requested = null
    }
    LaunchedEffect(selected, track?.key) {
        val uri = selected ?: return@LaunchedEffect
        if (track == null) return@LaunchedEffect
        if (requested != track.key) {
            error(R.string.track_changed)
        } else {
            busy = true
            try {
                val parsed = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { LocalLyrics.parse(it, track) }
                }
                if (parsed != null) { choice = parsed; return@LaunchedEffect }
                error(R.string.file_error)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error(R.string.file_error)
            } finally {
                busy = false
            }
        }
        selected = null
        requested = null
    }
    if (track == null) return
    fun close() {
        menu = false
        choice = null
        selected = null
        requested = null
    }
    fun apply(selection: LocalLyrics.Choice?) = work {
        if (!Karaoke.choose(track.key, selection)) error(R.string.track_changed)
        close()
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(status), color = N7Colors.InkMuted, style = N7Type.BodyS, modifier = Modifier.weight(1f))
        Text(stringResource(if (busy) R.string.file_busy else R.string.choose_words),
            modifier = Modifier.clickable(enabled = !busy, role = Role.Button) { menu = true }.padding(vertical = 12.dp),
            color = N7Colors.Ink, style = N7Type.BodyS)
    }
    if (!menu && choice == null) return
    val preview = choice
    AlertDialog(
        onDismissRequest = ::close,
        containerColor = N7Colors.Surface,
        title = { Text(track.title, style = N7Type.Title, color = N7Colors.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (preview != null) {
                    Text(stringResource(R.string.confirm_words), style = N7Type.BodyS, color = N7Colors.InkMuted)
                    preview.lyrics.lines.filter { it.text.isNotBlank() }.take(3).forEach {
                        Text(it.text, style = N7Type.Body, color = N7Colors.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    N7Button(stringResource(R.string.use_words), enabled = !busy, onClick = { apply(preview) }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(stringResource(if (local) R.string.local_words else R.string.file_hint), style = N7Type.BodyS, color = N7Colors.InkMuted)
                    N7Button(stringResource(R.string.pick_file), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        menu = false
                        requested = track.key
                        try { picker.launch(arrayOf("*/*")) }
                        catch (_: ActivityNotFoundException) { requested = null; error(R.string.file_error) }
                    })
                    if (local || (lyrics != null && lyrics !is Lyrics.Synced && track.durationMs <= Karaoke.MAX_SONG_MS)) {
                        N7Button(stringResource(if (local) R.string.reset_words else R.string.retry_words), enabled = !busy,
                            modifier = Modifier.fillMaxWidth(), variant = N7ButtonVariant.Secondary, onClick = {
                                if (local) apply(null) else { menu = false; Karaoke.retry(track.key) }
                            })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = ::close) {
                Text(stringResource(android.R.string.cancel), color = N7Colors.InkMuted)
            }
        },
    )
}
