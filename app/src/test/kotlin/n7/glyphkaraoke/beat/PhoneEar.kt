package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What [DrumEar] says of a sound, 48 kHz mono, heard as on the phone: 1024 samples every 20 ms, each capture scaled to its loudest sample, 8 bits. */
internal class PhoneEar(audio: FloatArray) {
    val drops = ArrayList<Double>()
    val off = ArrayList<Double>()
    val claps = ArrayList<Double>()
    var longest = 0.0

    /** The drops that stayed. */
    val real: List<Double> get() = drops.filter { d -> off.none { it - d in 0.0..DrumEar.CHECK_MS + 900 } }

    init {
        val ear = DrumEar()
        var end = 1024
        while (end <= audio.size) {
            val t = end / 48.0
            val h = ear.add(t, DrumEar.spectrum(bytes(audio, end - 1024)), 48_000.0)
            if (h.drop) drops += t
            if (h.off) off += t
            if (h.clap) claps += t
            longest = maxOf(longest, h.breakMs)
            end += 960
        }
    }

    private fun bytes(a: FloatArray, from: Int): ByteArray {
        val n = 1024
        var top = 0f
        for (i in 0 until n) top = maxOf(top, abs(a[from + i]))
        val re = DoubleArray(n) { if (top < 1e-4) 0.0 else Math.rint(a[from + it] / top * 127.0) / 128 }
        val im = DoubleArray(n)
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j or bit
            if (i < j) { val t = re[i]; re[i] = re[j]; re[j] = t }
        }
        var len = 2
        while (len <= n) {
            for (k in 0 until len / 2) {
                val wr = cos(-2 * PI * k / len); val wi = sin(-2 * PI * k / len)
                for (i in k until n step len) {
                    val h = i + len / 2
                    val vr = re[h] * wr - im[h] * wi; val vi = re[h] * wi + im[h] * wr
                    re[h] = re[i] - vr; im[h] = im[i] - vi; re[i] += vr; im[i] += vi
                }
            }
            len = len shl 1
        }
        fun b(v: Double) = Math.rint(v * 2 / n * 128).coerceIn(-128.0, 127.0).toInt().toByte()
        return ByteArray(n) { if (it == 0) b(re[0]) else if (it == 1) b(re[n / 2]) else if (it % 2 == 0) b(re[it / 2]) else b(im[it / 2]) }
    }
}
