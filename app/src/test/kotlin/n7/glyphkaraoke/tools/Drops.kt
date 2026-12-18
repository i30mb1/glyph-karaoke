package n7.glyphkaraoke.tools

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import n7.glyphkaraoke.beat.PhoneEar
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The drops heard in real tracks: `DROPS=<folder of .f32>` -> build/drops.txt. A track for it: `ffmpeg -i song.mp3 -ac 1 -ar 48000
 * -f f32le song.f32`. To listen for what it found, and for what it missed.
 */
class Drops {
    @Test
    fun `drops in real tracks`() {
        val dir = System.getenv("DROPS"); assumeTrue(dir != null)
        val rows = File(dir!!).listFiles { f -> f.extension == "f32" }!!.sorted().map { f ->
            // mapped, not read: an hour-long mix does not fit the memory of a test; its first five minutes do
            val a = RandomAccessFile(f, "r").use { r ->
                val b = r.channel.map(FileChannel.MapMode.READ_ONLY, 0, minOf(r.length(), 300L * 48_000 * 4)).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                FloatArray(b.remaining()).also { b.get(it) }
            }
            val h = PhoneEar(a)
            fun at(v: List<Double>) = v.joinToString { "%d:%04.1f".format((it / 60_000).toInt(), it / 1000 % 60) }
            "${f.name} (${a.size / 48000} s): drops ${at(h.real)}; taken back ${at(h.drops - h.real.toSet())}; claps ${h.claps.size}"
        }
        File("build/drops.txt").writeText(rows.joinToString("\n"))
    }
}
