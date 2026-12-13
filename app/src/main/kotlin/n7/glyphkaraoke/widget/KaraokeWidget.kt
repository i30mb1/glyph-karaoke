package n7.glyphkaraoke.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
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
import n7.glyphkaraoke.MainActivity
import n7.glyphkaraoke.R
import n7.glyphkaraoke.Settings
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.ToyMode
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.Karaoke
import n7.glyphkaraoke.player.NowPlaying

/** The home-screen widget, 4x2: the matrix with the same words and animations as the Glyph toy, and the line being sung. */
class KaraokeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = WidgetDriver.kick(context)
    override fun onEnabled(context: Context) = WidgetDriver.kick(context)
    override fun onDisabled(context: Context) = WidgetDriver.kick(context)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            WidgetDriver.kick(context)
            NowPlaying.togglePlayPause()
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "n7.glyphkaraoke.widget.TOGGLE"
    }
}

/**
 * Draws every karaoke widget. It runs its own [KaraokeEngine], fed like the toy's, about 6 frames a second while a song plays and
 * the screen is on; paused, idle or with the screen off it draws once and waits. The process stays alive anyway while the app
 * has notification access (the system keeps the listener bound), and the listener wakes this on connect. Main thread.
 */
object WidgetDriver {
    private const val FRAME_MS = 160L
    private val main = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var engine: KaraokeEngine? = null
    private var feeder: EngineFeeder? = null
    private var scope: CoroutineScope? = null
    private val matrix by lazy { MatrixBitmap() }
    private var last = 0L
    private var looping = false
    private var screenOn = true
    private var openApp: PendingIntent? = null
    private var toggle: PendingIntent? = null

    private val frame = Runnable { tick() }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            screenOn = i.action != Intent.ACTION_SCREEN_OFF
            schedule()
        }
    }

    /** A widget was added, removed or asked for an update, or the app woke up: start, stop or redraw. */
    fun kick(context: Context) {
        val a = context.applicationContext
        app = a
        if (ids(a).isEmpty()) { shutDown(a); return }
        if (engine == null) {
            val e = KaraokeEngine(Settings(a).options(), onToggle = NowPlaying::togglePlayPause)
            engine = e
            feeder = EngineFeeder(a, e).also { it.start() }
            screenOn = a.getSystemService(PowerManager::class.java).isInteractive
            a.registerReceiver(screen, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT) })
            val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            scope = s
            s.launch { Karaoke.state.collect { schedule() } }
            openApp = PendingIntent.getActivity(a, 0, Intent(a, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            toggle = PendingIntent.getBroadcast(a, 1, Intent(a, KaraokeWidget::class.java).setAction(KaraokeWidget.ACTION_TOGGLE), PendingIntent.FLAG_IMMUTABLE)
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

    private fun ids(a: Context): IntArray = AppWidgetManager.getInstance(a).getAppWidgetIds(ComponentName(a, KaraokeWidget::class.java))

    /** Draw now; keep drawing while something moves. */
    private fun schedule() {
        if (engine == null) return
        if (!looping) { last = SystemClock.elapsedRealtime(); tick() }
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
        val moving = screenOn && !locked && playing && e.mode != ToyMode.NO_ACCESS && e.mode != ToyMode.IDLE
        looping = moving
        main.removeCallbacks(frame)
        if (moving) main.postDelayed(frame, FRAME_MS)
    }

    private fun render(a: Context, e: KaraokeEngine, values: IntArray) {
        val views = RemoteViews(a.packageName, R.layout.widget_karaoke)
        views.setImageViewBitmap(R.id.widget_matrix, matrix.draw(values))
        views.setOnClickPendingIntent(R.id.widget_root, openApp)
        views.setOnClickPendingIntent(R.id.widget_matrix, toggle)
        val st = Karaoke.state.value
        val track = st.playback?.track
        when {
            e.mode == ToyMode.NO_ACCESS -> texts(views, "", a.getString(R.string.widget_no_access), null)
            track == null -> texts(views, "", a.getString(R.string.widget_nothing), null)
            else -> {
                val head = listOf(track.artist, track.title).filter { it.isNotBlank() }.joinToString(" — ")
                val lyrics = if (st.lyricsFor?.key == track.key) st.lyrics else null
                val t = (st.playback?.positionAt(SystemClock.elapsedRealtime()) ?: 0.0) - e.offsetMs
                val line = (lyrics as? Lyrics.Synced)?.let { LineAt.of(it.lines, t) }
                when {
                    lyrics == null -> texts(views, head, a.getString(R.string.widget_loading), null)
                    line == null -> texts(views, head, a.getString(R.string.widget_no_words), null)
                    else -> texts(views, head, sung(line), line.next)
                }
            }
        }
        AppWidgetManager.getInstance(a).updateAppWidget(ComponentName(a, KaraokeWidget::class.java), views)
    }

    /** The line with its sung part white and the rest grey. */
    private fun sung(line: LineAt): CharSequence {
        if (line.text.isEmpty()) return "♪"
        val s = SpannableStringBuilder(line.text)
        s.setSpan(ForegroundColorSpan(Color.WHITE), 0, line.sung, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        s.setSpan(ForegroundColorSpan(0xFF6B6B6B.toInt()), line.sung, line.text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return s
    }

    private fun texts(views: RemoteViews, head: String, line: CharSequence, next: String?) {
        views.setTextViewText(R.id.widget_head, head)
        views.setViewVisibility(R.id.widget_head, if (head.isEmpty()) View.GONE else View.VISIBLE)
        views.setTextViewText(R.id.widget_line, line)
        views.setTextViewText(R.id.widget_next, next ?: "")
        views.setViewVisibility(R.id.widget_next, if (next.isNullOrBlank()) View.GONE else View.VISIBLE)
    }
}
