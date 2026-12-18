package n7.glyphkaraoke.clip

import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.min

/** Writes a silent MP4 (H.264, [FPS] frames a second) with the phone's own encoder. Blocking: off the main thread. */
internal object ClipVideo {
    const val FPS = 30
    private const val MIME = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val WAIT_US = 10_000L

    /** The widest clip the phone's encoder takes: 1080 px, else 720. */
    fun width(): Int {
        val codec = MediaCodec.createEncoderByType(MIME)
        try {
            val video = codec.codecInfo.getCapabilitiesForType(MIME).videoCapabilities
            return if (video != null && video.areSizeAndRateSupported(1080, 1920, FPS.toDouble())) 1080 else 720
        } finally {
            codec.release()
        }
    }

    /** [frames] frames drawn by [draw] into [raster], written to [file]. [progress] may throw to stop it. */
    fun write(file: File, raster: ClipRaster, frames: Int, progress: (Int) -> Unit, draw: (Int) -> Unit) {
        val format = MediaFormat.createVideoFormat(MIME, raster.w, raster.h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, if (raster.w >= 1080) 10_000_000 else 6_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        }
        val codec = MediaCodec.createEncoderByType(MIME)
        var muxer: MediaMuxer? = null
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val out = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
            val info = MediaCodec.BufferInfo()
            var track = -1
            var sent = 0
            while (true) {
                if (sent <= frames) {
                    val i = codec.dequeueInputBuffer(if (sent == frames) WAIT_US else 0)
                    if (i >= 0) {
                        val time = sent * 1_000_000L / FPS
                        if (sent == frames) codec.queueInputBuffer(i, 0, 0, time, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        else {
                            progress(sent)
                            draw(sent)
                            val image = codec.getInputImage(i) ?: error("the encoder takes no picture")
                            fill(image, raster)
                            codec.queueInputBuffer(i, 0, raster.w * raster.h * 3 / 2, time, 0)
                        }
                        sent++
                    }
                }
                val o = codec.dequeueOutputBuffer(info, if (sent > frames) WAIT_US else 1000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = out.addTrack(codec.outputFormat); out.start() }
                if (o < 0) continue
                // the codec's own settings are in the format already
                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) out.writeSampleData(track, codec.getOutputBuffer(o)!!, info)
                codec.releaseOutputBuffer(o, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
            out.stop()
        } finally {
            runCatching { codec.stop() }
            codec.release()
            runCatching { muxer?.release() }
        }
    }

    private fun fill(image: Image, r: ClipRaster) {
        val (py, pu, pv) = image.planes
        rows(py.buffer, py.rowStride, r.y, r.w, r.h)
        val w = r.w / 2
        val h = r.h / 2
        if (pu.pixelStride == 1) { rows(pu.buffer, pu.rowStride, r.u, w, h); rows(pv.buffer, pv.rowStride, r.v, w, h); return }
        // the two colours in turn, as most encoders take them: U first or V first, told by writing to one and looking at the other
        val (first, second) = if (follows(pu.buffer, pv.buffer)) pu.buffer to pv.buffer else if (follows(pv.buffer, pu.buffer)) pv.buffer to pu.buffer else null to null
        if (pu.pixelStride == 2 && first != null && second != null) {
            val a = if (first === pu.buffer) r.u else r.v
            val b = if (first === pu.buffer) r.v else r.u
            val row = ByteArray(w * 2)
            for (y in 0 until h) {
                for (x in 0 until w) { row[2 * x] = a[y * w + x]; row[2 * x + 1] = b[y * w + x] }
                first.position(y * pu.rowStride)
                first.put(row, 0, min(row.size, first.remaining()))
            }
            second.put((h - 1) * pu.rowStride + 2 * (w - 1), b[h * w - 1]) // the buffer of the first may end one short
            return
        }
        for (y in 0 until h) for (x in 0 until w) {
            pu.buffer.put(y * pu.rowStride + x * pu.pixelStride, r.u[y * w + x])
            pv.buffer.put(y * pv.rowStride + x * pv.pixelStride, r.v[y * w + x])
        }
    }

    private fun follows(a: ByteBuffer, b: ByteBuffer): Boolean {
        a.put(1, 1)
        if (b.get(0) != 1.toByte()) return false
        a.put(1, 2)
        return b.get(0) == 2.toByte()
    }

    private fun rows(to: ByteBuffer, stride: Int, from: ByteArray, w: Int, h: Int) {
        for (y in 0 until h) { to.position(y * stride); to.put(from, y * w, w) }
    }
}
