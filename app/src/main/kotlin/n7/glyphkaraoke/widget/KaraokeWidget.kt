package n7.glyphkaraoke.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import n7.glyph.ui.support.Supporter
import n7.glyphkaraoke.MainActivity
import n7.glyphkaraoke.R
import n7.glyphkaraoke.Settings
import n7.glyphkaraoke.StageActivity
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.ToyMode
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.Karaoke
import n7.glyphkaraoke.player.NowPlaying

/** The home-screen widget, 4x2 (see also [MatrixWidget] and [LineWidget]): the matrix with the same words and animations as the Glyph toy, the line being sung, and back, play/pause, next. */
class KaraokeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = WidgetDriver.kick(context)
    override fun onEnabled(context: Context) = WidgetDriver.kick(context)
    override fun onDisabled(context: Context) = WidgetDriver.kick(context)

    override fun onReceive(context: Context, intent: Intent) {
        val act: (() -> Unit)? = when (intent.action) {
            ACTION_TOGGLE -> NowPlaying::togglePlayPause
            ACTION_PREV -> NowPlaying::previous
            ACTION_NEXT -> NowPlaying::next
            else -> null
        }
        if (act != null) {
            WidgetDriver.kick(context)
            act()
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        /** Every kind of karaoke widget; [WidgetDriver] draws them all from one engine. */
        val KINDS = listOf(KaraokeWidget::class.java, MatrixWidget::class.java, LineWidget::class.java)
        const val ACTION_TOGGLE = "n7.glyphkaraoke.widget.TOGGLE"
        const val ACTION_PREV = "n7.glyphkaraoke.widget.PREV"
        const val ACTION_NEXT = "n7.glyphkaraoke.widget.NEXT"
    }
}

/** The small widget, 2x2: only the matrix. */
class MatrixWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = WidgetDriver.kick(context)
    override fun onEnabled(context: Context) = WidgetDriver.kick(context)
    override fun onDisabled(context: Context) = WidgetDriver.kick(context)
}

/** The wide widget, 4x1: only the line being sung. */
class LineWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = WidgetDriver.kick(context)
    override fun onEnabled(context: Context) = WidgetDriver.kick(context)
    override fun onDisabled(context: Context) = WidgetDriver.kick(context)
}

/**
 * Draws every karaoke widget. It runs its own [KaraokeEngine], fed like the toy's, 25 frames a second like the matrix itself
 * (each frame is due at a fixed time, so a slow one does not push the rest back) while a song plays and the screen is on; paused, idle or with the screen off it draws once and waits. The process stays alive anyway while the app
 * has notification access (the system keeps the listener bound), and the listener wakes this on connect. Main thread.
 */
object WidgetDriver {
    private const val FRAME_MS = 40L
    /** With only line widgets nothing moves but the light along the line: ten frames a second are plenty. */
    private const val LINE_FRAME_MS = 100L
    private val main = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var engine: KaraokeEngine? = null
    private var feeder: EngineFeeder? = null
    private var scope: CoroutineScope? = null
    private val matrix by lazy { MatrixBitmap() }
    private var last = 0L
    /** When the next frame is due (uptime), so the frames keep an even beat. */
    private var due = 0L
    private var looping = false
    private var screenOn = true
    /** The app's own screens now in front. Going from one to another the new one comes before the old one leaves. */
    private val covers = HashSet<Any>()
    private val covered get() = covers.isNotEmpty()
    /** What the widgets show now: the same again is not sent. */
    private var sent: Any? = null
    private var openApp: PendingIntent? = null
    private var openStage: PendingIntent? = null
    /** Which kinds have widgets on the home screen, asked again on every [kick]. */
    private var kinds: List<Class<*>> = emptyList()
    private var toggle: PendingIntent? = null
    private var prev: PendingIntent? = null
    private var next: PendingIntent? = null

    private val frame = Runnable { tick() }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            screenOn = i.action != Intent.ACTION_SCREEN_OFF
            schedule()
        }
    }

    /** The app's own screen is in front ([on]) or gone: the home screen, and the widget, cannot be seen behind it. */
    fun coveredBy(context: Context, on: Boolean) {
        if (on) covers += context else covers -= context
        if (!covered) kick(context) else schedule()
    }

    /** A widget was added, removed or asked for an update, or the app woke up: start, stop or redraw. */
    fun kick(context: Context) {
        val a = context.applicationContext
        app = a
        sent = null
        val mgr = AppWidgetManager.getInstance(a)
        kinds = KaraokeWidget.KINDS.filter { mgr.getAppWidgetIds(ComponentName(a, it)).isNotEmpty() }
        if (kinds.isEmpty()) { shutDown(a); return }
        if (engine == null) {
            val e = KaraokeEngine(Settings(a).options(), onToggle = NowPlaying::togglePlayPause, build = EngineFeeder.background)
            engine = e
            feeder = EngineFeeder(a, e).also { it.start() }
            screenOn = a.getSystemService(PowerManager::class.java).isInteractive
            a.registerReceiver(screen, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT) })
            val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            scope = s
            s.launch { Karaoke.state.collect { schedule() } }
            openApp = PendingIntent.getActivity(a, 0, Intent(a, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            openStage = PendingIntent.getActivity(a, 4, Intent(a, StageActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            toggle = PendingIntent.getBroadcast(a, 1, Intent(a, KaraokeWidget::class.java).setAction(KaraokeWidget.ACTION_TOGGLE), PendingIntent.FLAG_IMMUTABLE)
            prev = PendingIntent.getBroadcast(a, 2, Intent(a, KaraokeWidget::class.java).setAction(KaraokeWidget.ACTION_PREV), PendingIntent.FLAG_IMMUTABLE)
            next = PendingIntent.getBroadcast(a, 3, Intent(a, KaraokeWidget::class.java).setAction(KaraokeWidget.ACTION_NEXT), PendingIntent.FLAG_IMMUTABLE)
        }
        feeder?.reloadSettings()
        schedule()
    }

    private fun shutDown(a: Context) {
        main.removeCallbacks(frame)
        looping = false
        if (engine == null) return
        scope?.cancel(); scope = null
        feeder?.stop(); feeder = null
        engine = null
        runCatching { a.unregisterReceiver(screen) }
    }

    /** Draw now; keep drawing while something moves. */
    private fun schedule() {
        if (engine == null) return
        if (!looping) { last = SystemClock.elapsedRealtime(); due = SystemClock.uptimeMillis(); tick() }
    }

    private fun tick() {
        val a = app ?: return
        val e = engine ?: return
        val now = SystemClock.elapsedRealtime()
        val values = e.frame((now - last).coerceIn(0, 1000))
        last = now
        render(a, e, values)
        val playing = Karaoke.state.value.playback?.playing == true
        // nobody sees the home screen while the phone is locked: draw again when it is unlocked
        val locked = a.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked
        val moving = screenOn && !locked && !covered && playing && e.mode != ToyMode.NO_ACCESS && e.mode != ToyMode.IDLE
        looping = moving
        main.removeCallbacks(frame)
        if (moving) {
            // the next beat after this one; if this frame ran late past it, the one after that, never a burst
            val up = SystemClock.uptimeMillis()
            val step = if (kinds == listOf(LineWidget::class.java)) LINE_FRAME_MS else FRAME_MS
            due += step
            if (due <= up) due = up + step - (up - due) % step
            main.postAtTime(frame, due)
        }
    }

    private fun render(a: Context, e: KaraokeEngine, values: IntArray) {
        val mgr = AppWidgetManager.getInstance(a)
        val st = Karaoke.state.value
        val track = st.playback?.track
        val playing = st.playback?.let { it.playing || it.starting } == true
        val colors = Settings(a).colors(Supporter.owned(a))
        val texts = texts(a, e)
        // between two steps of a picture the frame is the same: the launcher need not hear of it
        val now = listOf(values.contentHashCode(), if (colors) e.colors.contentHashCode() else 0, colors, texts.key, track, playing, e.mode)
        if (now == sent) return
        sent = now
        // the matrix is drawn once a frame, and only when some widget shows it
        val bitmap = if (kinds.any { it != LineWidget::class.java }) matrix.draw(values, if (colors) e.colors else null) else null
        // a white frame is brightness only and takes its white here; a coloured one is shown as it is
        val filter = if (colors) android.graphics.Color.TRANSPARENT else android.graphics.Color.WHITE
        for (kind in kinds) {
            val views = when (kind) {
                MatrixWidget::class.java -> RemoteViews(a.packageName, R.layout.widget_matrix).apply {
                    setImageViewBitmap(R.id.widget_matrix, bitmap)
                    setInt(R.id.widget_matrix, "setColorFilter", filter)
                    setOnClickPendingIntent(R.id.widget_root, toggle)
                    setOnClickPendingIntent(R.id.widget_matrix, toggle)
                }
                LineWidget::class.java -> RemoteViews(a.packageName, R.layout.widget_line).apply {
                    setTextViewText(R.id.widget_line, texts.line)
                    setOnClickPendingIntent(R.id.widget_root, openStage)
                    setOnClickPendingIntent(R.id.widget_line, openStage)
                    play(a, this, track != null && e.mode != ToyMode.NO_ACCESS, playing)
                }
                else -> RemoteViews(a.packageName, R.layout.widget_karaoke).apply {
                    setImageViewBitmap(R.id.widget_matrix, bitmap)
                    setInt(R.id.widget_matrix, "setColorFilter", filter)
                    setOnClickPendingIntent(R.id.widget_root, openApp)
                    setOnClickPendingIntent(R.id.widget_matrix, toggle)
                    // the buttons: only while there is a player to drive
                    setViewVisibility(R.id.widget_controls, if (track == null || e.mode == ToyMode.NO_ACCESS) View.INVISIBLE else View.VISIBLE)
                    play(a, this, true, playing)
                    setOnClickPendingIntent(R.id.widget_prev, prev)
                    setOnClickPendingIntent(R.id.widget_next_track, next)
                    // every view keeps its place whatever is in it: an empty one stays as a blank line
                    setTextViewText(R.id.widget_head, texts.head)
                    setTextViewText(R.id.widget_line, texts.line)
                    setTextViewText(R.id.widget_next, texts.next.orEmpty())
                }
            }
            mgr.updateAppWidget(ComponentName(a, kind), views)
        }
    }

    private fun play(a: Context, views: RemoteViews, shown: Boolean, playing: Boolean) {
        views.setViewVisibility(R.id.widget_play, if (shown) View.VISIBLE else View.INVISIBLE)
        views.setImageViewResource(R.id.widget_play, if (playing) R.drawable.ic_pause else R.drawable.ic_play)
        views.setContentDescription(R.id.widget_play, a.getString(if (playing) R.string.control_pause else R.string.control_play))
        views.setOnClickPendingIntent(R.id.widget_play, toggle)
    }

    /** [key]: the same for the same words lit up to the same place. */
    private class Texts(val head: String, val line: CharSequence, val next: String?, sung: Int = 0) {
        val key = listOf(head, line.toString(), next, sung)
    }

    private fun texts(a: Context, e: KaraokeEngine): Texts {
        val st = Karaoke.state.value
        val track = st.playback?.track
        return when {
            e.mode == ToyMode.NO_ACCESS -> Texts("", a.getString(R.string.widget_no_access), null)
            track == null -> Texts("", a.getString(R.string.widget_nothing), null)
            else -> {
                val head = listOf(track.artist, track.title).filter { it.isNotBlank() }.joinToString(" — ")
                val lyrics = if (st.lyricsFor?.key == track.key) st.lyrics else null
                val t = (st.playback?.positionAt(SystemClock.elapsedRealtime()) ?: 0.0) - e.offsetMs
                val line = (lyrics as? Lyrics.Synced)?.let { LineAt.of(it.lines, t) }
                when {
                    lyrics == null -> Texts(head, a.getString(R.string.widget_loading), null)
                    line == null -> Texts(head, a.getString(R.string.widget_no_words), null)
                    else -> Texts(head, sung(line), line.next, line.sung)
                }
            }
        }
    }

    /** The line with its sung part white and the rest grey. */
    private fun sung(line: LineAt): CharSequence {
        if (line.text.isEmpty()) return "♪"
        val s = SpannableStringBuilder(line.text)
        s.setSpan(ForegroundColorSpan(0xFFFFFFFF.toInt()), 0, line.sung, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        s.setSpan(ForegroundColorSpan(0xFF6B6B6B.toInt()), line.sung, line.text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return s
    }
}
