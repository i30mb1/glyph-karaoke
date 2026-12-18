package n7.glyphkaraoke.beat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import kotlin.math.hypot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hears the beat of whatever the phone plays: the system Visualizer on the output mix (session 0), the sound going out to
 * the speaker or to headphones alike; nothing is recorded or kept, each spectrum only feeds [KickPicker] and is dropped.
 *
 * Its own thread reads the last 1024 samples every [POLL_MS] (`getFft`): the windows overlap, so no hit slips between them
 * (the Visualizer's own callback comes only ~19 times a second with 21 ms of sound each, and missed most kicks). Every hit
 * goes to the [Listener]s at once on the main thread. Needs the record-audio permission (Android asks it for any look at
 * the sound). One Visualizer for the whole app (two of them fight over the output mix), held by leases.
 */
object BeatListener {

    enum class Status { OFF, NO_PERMISSION, LISTENING, UNAVAILABLE }

    /** Hits are heard, about one every [periodMs]. */
    data class Beat(val periodMs: Double) {
        val bpm: Double get() = 60_000 / periodMs
    }

    data class State(val status: Status, val beat: Beat?)

    /**
     * What is heard, on the main thread, at [at] (elapsedRealtime ms): a [hit], or not when only the level changed; the claps,
     * the break and the drop in [drums].
     */
    fun interface Listener {
        fun heard(at: Long, hit: Boolean, periodMs: Double, level: Double, drums: DrumEar.Heard)
    }

    private val _state = MutableStateFlow(State(Status.OFF, null))
    val state: StateFlow<State> = _state.asStateFlow()

    private const val TAG = "BeatListener"
    private const val POLL_MS = 20L
    /** No hit this long: no beat to show on the app screen. */
    private const val BEAT_GONE_MS = 2500L
    private const val BANDS_STALE_MS = 300L

    private val main = Handler(Looper.getMainLooper())
    private val holders = HashSet<Any>()
    private val listeners = ArrayList<Listener>()
    private var worker: Worker? = null
    /** The last worker stopped: a new one waits for it to let go of the Visualizer. */
    private var stopped: Worker? = null
    private var retryAt = 0L

    /** The live equalizer ([BandMeter]) of the last spectrum, written by the listening thread 50 times a second. */
    @Volatile private var bands: FloatArray? = null
    @Volatile private var bandsAt = 0L

    /**
     * The bars and caps of the sound playing now, for the equalizer in the pauses; null when nothing is heard (not
     * listening, or the last spectrum is older than [BANDS_STALE_MS]). Any thread.
     */
    fun spectrum(): FloatArray? = bands?.takeIf { worker != null && SystemClock.elapsedRealtime() - bandsAt < BANDS_STALE_MS }

    /**
     * The share of the voice band in the sound ([VoiceBand]) of the last minute, with the `elapsedRealtime` each value is of:
     * written by the listening thread, read by [n7.glyphkaraoke.player.VoiceSync] to find how far the words are off the voice.
     */
    object VoiceTrace {
        private const val SIZE = 3000 // a minute at 50 a second
        private val times = LongArray(SIZE)
        private val values = DoubleArray(SIZE)
        private var next = 0
        private var count = 0

        @Synchronized fun add(at: Long, value: Double) {
            times[next] = at
            values[next] = value
            next = (next + 1) % SIZE
            if (count < SIZE) count++
        }

        /** The values heard after [since] (elapsedRealtime), oldest first. */
        @Synchronized fun since(since: Long): Pair<LongArray, DoubleArray> {
            val t = ArrayList<Long>(count)
            val v = ArrayList<Double>(count)
            for (k in 0 until count) {
                val i = (next - count + k + SIZE) % SIZE
                if (times[i] > since) { t += times[i]; v += values[i] }
            }
            return t.toLongArray() to v.toDoubleArray()
        }
    }

    /** [listener] gets every hit heard (or no longer does, [on] false). Main thread. */
    fun listen(listener: Listener, on: Boolean) {
        if (on) { if (listener !in listeners) listeners += listener } else listeners -= listener
    }

    /** [holder] wants the beat (or no longer does, [on] false). Starts and stops the listening as needed. Main thread. */
    fun hold(context: Context, holder: Any, on: Boolean) {
        if (on) holders += holder else holders -= holder
        if (holders.isEmpty()) {
            worker?.let { it.running = false; stopped = it }
            worker = null
            _state.value = State(Status.OFF, null)
            return
        }
        if (worker != null) return
        val app = context.applicationContext
        if (app.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _state.value = State(Status.NO_PERMISSION, null); return
        }
        if (SystemClock.elapsedRealtime() < retryAt) return
        _state.value = State(Status.LISTENING, null)
        worker = Worker(stopped).also { it.start() }
        stopped = null
    }

    /** Busy (another app holds the output mix) or not offered on this phone: say so and try again in a while. */
    private fun failed(w: Worker, e: Exception?) {
        Log.w(TAG, "no Visualizer", e)
        main.post {
            if (worker !== w) return@post
            worker = null
            retryAt = SystemClock.elapsedRealtime() + 30_000
            _state.value = State(Status.UNAVAILABLE, null)
        }
    }

    private class Worker(private val before: Worker?) : Thread("karaoke-beat") {
        @Volatile var running = true

        override fun run() {
            before?.join(1000)
            if (!running) return
            val v = try {
                Visualizer(0).apply {
                    enabled = false
                    captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
                    scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                    enabled = true
                }
            } catch (e: Exception) {
                failed(this, e); return
            }
            try {
                loop(v)
            } catch (e: Exception) {
                failed(this, e)
            } finally {
                runCatching { v.enabled = false; v.release() }
            }
        }

        private fun loop(v: Visualizer) {
            val fft = ByteArray(v.captureSize)
            val rate = v.samplingRate / 1000.0 // mHz
            val detector = OnsetDetector()
            val picker = KickPicker()
            val meter = BandMeter()
            val voice = VoiceBand()
            val ear = DrumEar()
            var lastRead = 0L
            val n = fft.size / 2
            val mags = FloatArray(n)
            var next = SystemClock.elapsedRealtime()
            var silentSince = next
            var lastKick = 0L
            var frames = 0
            var errors = 0
            var loggedAt = next
            var polls = 0
            var kicks = 0
            var peak = 0.0
            var shown: BeatListener.State? = null
            while (running) {
                val status = v.getFft(fft)
                val now = SystemClock.elapsedRealtime()
                if (status != Visualizer.SUCCESS) {
                    if (++errors > 50) { failed(this, null); return }
                } else {
                    errors = 0
                    // fft: [0] the 0 Hz real part, [1] the Nyquist real part, then real and imaginary pairs of bins 1 until n/2
                    var energy = 0f
                    for (k in 1 until n) {
                        val m = hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat())
                        mags[k] = m / 128f
                        energy += m
                    }
                    if (energy > 0) silentSince = now
                    bands = meter.feed(mags, rate, if (lastRead == 0L) POLL_MS.toDouble() else (now - lastRead).toDouble())
                    bandsAt = now
                    lastRead = now
                    voice.feed(mags, rate)?.let {
                        VoiceTrace.add(now - (VoiceBand.DELAY * POLL_MS + VoiceBand.CAPTURE_HALF_MS).toLong(), it)
                    }
                    val onset = detector.process(mags, rate)
                    peak = maxOf(peak, onset)
                    val kick = picker.add(now.toDouble(), onset, detector.loud)
                    if (kick) { lastKick = now; kicks++ }
                    val drums = ear.add(now.toDouble(), DrumEar.spectrum(fft), rate)
                    if (n7.glyphkaraoke.BuildConfig.DEBUG && (drums.drop || drums.off)) Log.d(TAG, if (drums.drop) "drop" else "no drop after all")
                    polls++
                    // every hit at once, and the level ten times a second
                    if (kick || drums.clap || drums.drop || drums.off || ++frames % 5 == 0) {
                        val period = picker.periodMs
                        val level = picker.level
                        // some phones give only zeros: say so after 10 s of silence while something should be playing
                        val st = BeatListener.State(
                            if (now - silentSince > 10_000) Status.UNAVAILABLE else Status.LISTENING,
                            if (now - lastKick < BEAT_GONE_MS) Beat(period) else null,
                        )
                        val changed = st != shown
                        shown = st
                        main.post {
                            if (worker !== this) return@post
                            for (l in listeners.toList()) l.heard(now, kick, period, level, drums)
                            if (changed) _state.value = st
                        }
                    }
                    if (n7.glyphkaraoke.BuildConfig.DEBUG && now - loggedAt >= 2000) {
                        val s = (now - loggedAt) / 1000.0
                        Log.d(TAG, "%.0f reads/s, %.1f hits/s, period %.0f ms (%.0f BPM), level %.2f, onset peak %.1f, energy %.0f, bars %s".format(
                            polls / s, kicks / s, picker.periodMs, 60_000 / picker.periodMs, picker.level, peak, energy,
                            bands?.take(BandMeter.BANDS)?.joinToString(" ") { "%.1f".format(it) }))
                        loggedAt = now; polls = 0; kicks = 0; peak = 0.0
                    }
                }
                next += POLL_MS
                val wait = next - SystemClock.elapsedRealtime()
                if (wait > 0) sleep(wait) else next = SystemClock.elapsedRealtime()
            }
        }
    }
}
