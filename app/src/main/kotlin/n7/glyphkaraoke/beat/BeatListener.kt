package n7.glyphkaraoke.beat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import kotlin.math.hypot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hears the beat of whatever the phone plays: the system Visualizer on the output mix (session 0) gives about 20 spectra a
 * second of the sound going out, to the speaker or to headphones alike; nothing is recorded or kept, the spectra only feed
 * [BeatTracker]. Needs the record-audio permission (Android asks it for any look at the sound). One Visualizer for the whole
 * app (two of them fight over the output mix), held by leases. [hold] and [heard] on the main thread; the Visualizer lives
 * on its own thread, which gets its spectra and fits the beat (that fit took a quarter of the main thread and made the
 * screen stutter).
 */
object BeatListener {

    enum class Status { OFF, NO_PERMISSION, LISTENING, UNAVAILABLE }

    data class State(val status: Status, val beat: Beat?)

    private val _state = MutableStateFlow(State(Status.OFF, null))
    val state: StateFlow<State> = _state.asStateFlow()

    private const val TAG = "BeatListener"
    private val main = Handler(Looper.getMainLooper())
    /** The Visualizer is made here, so its spectra come here too. */
    private val worker by lazy { Handler(HandlerThread("beat").apply { start() }.looper) }
    private val holders = HashSet<Any>()
    private var viz: Visualizer? = null
    private val detector = OnsetDetector()
    private val tracker = BeatTracker()
    private var retryAt = 0L
    private var silentSince = 0L
    private var loggedAt = 0L
    private var captures = 0L

    /** [holder] wants the beat (or no longer does, [on] false). Starts and stops the Visualizer as needed. */
    fun hold(context: Context, holder: Any, on: Boolean) {
        if (on) holders += holder else holders -= holder
        val want = holders.isNotEmpty()
        if (want && context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _state.value = State(Status.NO_PERMISSION, null); return
        }
        worker.post { apply(want) }
    }

    /** On the worker: start or stop the Visualizer. */
    private fun apply(want: Boolean) {
        if (!want) { release(); _state.value = State(Status.OFF, null); return }
        if (viz != null) return
        if (SystemClock.elapsedRealtime() < retryAt) return
        try {
            val v = Visualizer(0)
            v.enabled = false
            v.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
            v.scalingMode = Visualizer.SCALING_MODE_NORMALIZED
            val rate = v.samplingRate / 1000.0 // mHz
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(vz: Visualizer, waveform: ByteArray, samplingRate: Int) {}
                override fun onFftDataCapture(vz: Visualizer, fft: ByteArray, samplingRate: Int) = onFft(fft, rate)
            }, Visualizer.getMaxCaptureRate(), false, true)
            v.enabled = true
            viz = v
            tracker.reset(); detector.reset()
            silentSince = SystemClock.elapsedRealtime()
            _state.value = State(Status.LISTENING, null)
        } catch (e: Exception) {
            // busy (another app holds the output mix) or not offered on this phone: try again in a while
            Log.w(TAG, "no Visualizer", e)
            retryAt = SystemClock.elapsedRealtime() + 30_000
            _state.value = State(Status.UNAVAILABLE, null)
        }
    }

    private fun release() {
        viz?.let { runCatching { it.enabled = false; it.release() } }
        viz = null
        tracker.reset(); detector.reset()
    }

    private fun onFft(fft: ByteArray, rate: Double) {
        val now = SystemClock.elapsedRealtime()
        // fft: [0] the 0 Hz real part, [1] the Nyquist real part, then real and imaginary pairs of bins 1 until n/2
        val n = fft.size / 2
        val mags = FloatArray(n)
        var energy = 0f
        for (k in 1 until n) {
            val m = hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat())
            mags[k] = m / 128f
            energy += m
        }
        if (energy > 0) silentSince = now
        val onset = detector.process(mags, rate)
        val beat = tracker.add(now.toDouble(), onset)
        captures++
        if (n7.glyphkaraoke.BuildConfig.DEBUG && now - loggedAt > 2000) {
            Log.d(TAG, "captures ${captures * 1000 / (now - loggedAt)}/s energy $energy rate $rate fit ${"%.2f".format(tracker.lastScore)} at ${"%.1f".format(tracker.lastBpm)} beat ${beat?.bpm}")
            loggedAt = now; captures = 0
        }
        // some phones give only zeros: say so after 10 s of silence while something should be playing
        val status = if (now - silentSince > 10_000) Status.UNAVAILABLE else Status.LISTENING
        val s = State(status, beat)
        if (s != _state.value) main.post { _state.value = s }
    }

    /**
     * The beat as it is heard: the onsets are seen about 30 ms after the hit (half a capture), and the sound leaves the
     * speaker [outputLatencyMs] after the mix. Returns (period, ms since the last beat heard) or null.
     */
    fun heard(outputLatencyMs: Double): Pair<Double, Double>? {
        val b = _state.value.beat ?: return null
        if (b.confidence <= 0) return null
        val shifted = b.copy(anchorMs = b.anchorMs - CAPTURE_DELAY_MS + outputLatencyMs)
        return b.periodMs to shifted.sinceBeat(SystemClock.elapsedRealtime().toDouble())
    }

    private const val CAPTURE_DELAY_MS = 30.0
}
