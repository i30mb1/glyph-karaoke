package n7.glyphkaraoke.player

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import n7.glyphkaraoke.BuildConfig
import n7.glyphkaraoke.lyrics.TrackInfo

/** The playing session as the player reports it. [positionAt] gives the song position at an `elapsedRealtime`. */
data class Playback(
    val track: TrackInfo,
    val playing: Boolean,
    val positionMs: Long,
    val updatedAt: Long,
    val speed: Float,
    val packageName: String,
    /** Not playing yet but about to: buffering, connecting or skipping to another song. */
    val starting: Boolean = false,
) {
    fun positionAt(realtime: Long): Double {
        if (!playing || updatedAt <= 0) return positionMs.toDouble()
        val speed = if (speed > 0f) speed else 1f // some players report 0 while playing
        return positionMs + (realtime - updatedAt) * speed.toDouble()
    }
}

/**
 * The album art the player gives with the track [trackKey]: a picture, else a `content:` address of one; both null when it
 * gives none.
 */
class Art(val trackKey: String, val bitmap: Bitmap?, val uri: String?)

/** A song waiting in the player's queue, as the queue names it (no length: queues do not give it). */
data class QueuedSong(val title: String, val artist: String)

/**
 * Follows the media sessions of other apps. Needs notification access (the system only lets a notification listener call
 * `getActiveSessions`); the notifications themselves are never read. Lives as long as anyone holds a [start] lease.
 */
object NowPlaying {

    /** `MediaMetadata.METADATA_KEY_ADVERTISEMENT`, hidden from the public SDK. */
    private const val KEY_ADVERTISEMENT = "android.media.metadata.ADVERTISEMENT"

    private val STARTING = setOf(
        PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING, PlaybackState.STATE_SKIPPING_TO_NEXT,
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS, PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM,
    )

    private val _state = MutableStateFlow<Playback?>(null)
    val state: StateFlow<Playback?> = _state.asStateFlow()

    /** The next songs in the playing app's queue, after the one that plays; empty when the app does not share its queue. */
    private val _upNext = MutableStateFlow<List<QueuedSong>>(emptyList())
    val upNext: StateFlow<List<QueuedSong>> = _upNext.asStateFlow()
    private const val UP_NEXT = 3

    /** The album art of the playing track: taken once a track, again only while it had none (some players send it later). */
    private val _art = MutableStateFlow<Art?>(null)
    val art: StateFlow<Art?> = _art.asStateFlow()
    private var lastQueueLog = ""

    private val main = Handler(Looper.getMainLooper())
    private var users = 0
    private var attached = false
    private var manager: MediaSessionManager? = null
    private var listenerComponent: ComponentName? = null
    private val controllers = LinkedHashMap<MediaSession.Token, MediaController>()
    private var current: MediaController? = null
    private var appContext: Context? = null

    fun hasAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** Starts following the sessions (main thread). Every [start] needs one [stop]. */
    fun start(context: Context) {
        users++
        if (users > 1) { recheck(); return }
        appContext = context.applicationContext
        listenerComponent = ComponentName(context, MediaListener::class.java)
        manager = context.getSystemService(MediaSessionManager::class.java)
        attach()
    }

    fun stop() {
        if (users == 0) return
        users--
        if (users > 0) return
        detach()
    }

    /** Called when notification access may have changed (the listener connected, the app came back to the front). */
    fun refresh() {
        if (users == 0) return
        detach()
        attach()
    }

    /** A screen came up: look at the sessions again without letting go of them (letting go took the words off every surface). */
    fun recheck() {
        val ctx = appContext ?: return
        if (attached && hasAccess(ctx)) rescan() else refresh()
    }

    fun togglePlayPause() {
        val c = current ?: return
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) c.transportControls.pause() else c.transportControls.play()
    }

    /** The previous track (most players go back to the start of the song first if it has played a few seconds). */
    fun previous() { current?.transportControls?.skipToPrevious() }

    fun next() { current?.transportControls?.skipToNext() }

    /** True when the sound goes to Bluetooth, which adds about 200 ms of delay. */
    fun bluetoothOutput(context: Context): Boolean {
        val am = context.getSystemService(AudioManager::class.java) ?: return false
        // where music goes now, not just what is connected: headphones in the case do not delay the speaker
        val media = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val bt = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_BLE_BROADCAST,
        )
        val devices = try {
            am.getAudioDevicesForAttributes(media)
        } catch (_: Exception) {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }
        return devices.any { it.type in bt }
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { list -> main.post { follow(list.orEmpty()) } }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) = publish()
        override fun onSessionDestroyed() {
            main.post { rescan() }
        }
    }

    private fun rescan() {
        val m = manager ?: return
        try { follow(m.getActiveSessions(listenerComponent)) } catch (_: SecurityException) { detach() }
    }

    private fun attach() {
        val m = manager ?: return
        val ctx = appContext ?: return
        if (!hasAccess(ctx)) { _state.value = null; return }
        try {
            m.addOnActiveSessionsChangedListener(sessionsChanged, listenerComponent, main)
            attached = true
            follow(m.getActiveSessions(listenerComponent))
        } catch (e: SecurityException) {
            _state.value = null
        }
    }

    private fun detach() {
        attached = false
        try { manager?.removeOnActiveSessionsChangedListener(sessionsChanged) } catch (_: Exception) {}
        controllers.values.forEach { it.unregisterCallback(callback) }
        controllers.clear()
        current = null
        _state.value = null
        _upNext.value = emptyList()
        _art.value = null
    }

    private fun follow(list: List<MediaController>) {
        val keep = list.associateBy { it.sessionToken }
        controllers.keys.filter { it !in keep }.forEach { controllers.remove(it)?.unregisterCallback(callback) }
        for ((token, c) in keep) if (token !in controllers) { controllers[token] = c; c.registerCallback(callback, main) }
        publish()
    }

    /** The session to show: the one playing (the most recently updated if several), else the last paused one. */
    private fun publish() {
        val all = controllers.values.filter { it.metadata != null && it.playbackState != null }
        val playing = all.filter { it.playbackState!!.state == PlaybackState.STATE_PLAYING }
        val pick = playing.maxByOrNull { it.playbackState!!.lastPositionUpdateTime }
            ?: all.filter { it.packageName == current?.packageName }.firstOrNull()
            ?: all.firstOrNull { it.playbackState!!.state == PlaybackState.STATE_PAUSED }
        current = pick
        _state.value = pick?.let(::toPlayback)?.let(::steady)
        val key = _state.value?.track?.key
        if (pick != null && key != null) {
            val had = _art.value
            if (had?.trackKey != key || had.bitmap == null && had.uri == null) {
                val a = artOf(pick, key)
                if (had?.trackKey != key || a.bitmap != null || a.uri != null) _art.value = a
            }
        }
        val next = pick?.let(::upNextOf).orEmpty()
        if (next != _upNext.value) _upNext.value = next
    }

    /**
     * The songs after the playing one in [c]'s queue: found by the active queue item, else by the playing title. Yandex Music's
     * "Моя волна" ends at the playing song (it picks the next one as it goes); albums and playlists list what comes.
     */
    private fun upNextOf(c: MediaController): List<QueuedSong> {
        val queue = try { c.queue } catch (_: Exception) { null } ?: return emptyList()
        if (queue.isEmpty()) return emptyList()
        val active = c.playbackState?.activeQueueItemId ?: MediaSession.QueueItem.UNKNOWN_ID.toLong()
        var at = queue.indexOfFirst { it.queueId == active }
        if (at < 0) {
            val title = c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return emptyList()
            at = queue.indexOfFirst { it.description.title?.toString() == title }
        }
        if (BuildConfig.DEBUG) "${c.packageName} queue ${queue.size}, playing at $at".let { if (it != lastQueueLog) { lastQueueLog = it; Log.d("NowPlaying", it) } }
        if (at < 0) return emptyList()
        return queue.drop(at + 1).take(UP_NEXT).mapNotNull { item ->
            val title = item.description.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            QueuedSong(title, item.description.subtitle?.toString().orEmpty())
        }
    }

    private fun artOf(c: MediaController, key: String): Art {
        val md = c.metadata ?: return Art(key, null, null)
        val bitmap = try {
            md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        } catch (_: Exception) { null }
        // only pictures on the phone: a web address would be one more site the app talks to
        val uri = listOf(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, MediaMetadata.METADATA_KEY_ART_URI, MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            .firstNotNullOfOrNull { k -> md.getString(k)?.takeIf { it.startsWith("content:") || it.startsWith("android.resource:") } }
        return Art(key, bitmap, uri)
    }

    /**
     * YouTube Music sometimes reports position 0 in the middle of a song with a fresh timestamp. A jump back to the first
     * 1.5 s of the same playing track after more than 5 s played is taken for that glitch and ignored; real seeks there are rare.
     */
    private fun steady(p: Playback): Playback {
        val prev = _state.value ?: return p
        if (prev.track != p.track || !prev.playing || !p.playing) return p
        val now = SystemClock.elapsedRealtime()
        return if (p.positionMs <= 1500 && prev.positionAt(now) > 5000) prev else p
    }

    private fun toPlayback(c: MediaController): Playback? {
        val md = c.metadata ?: return null
        val ps = c.playbackState ?: return null
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: return null
        // Spotify Free: ads come as tracks; they have no words
        if (md.getLong(KEY_ADVERTISEMENT) != 0L || md.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)?.startsWith("spotify:ad:") == true) return null
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val track = TrackInfo(title, artist, md.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(), md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0))
        val playing = ps.state == PlaybackState.STATE_PLAYING
        val updated = ps.lastPositionUpdateTime
        return Playback(
            track = track,
            playing = playing,
            positionMs = ps.position.coerceAtLeast(0),
            updatedAt = if (updated > 0) updated else SystemClock.elapsedRealtime(),
            speed = ps.playbackSpeed,
            packageName = c.packageName,
            starting = ps.state in STARTING,
        )
    }
}
