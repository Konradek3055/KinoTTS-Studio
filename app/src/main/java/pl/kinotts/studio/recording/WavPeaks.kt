package pl.kinotts.studio.recording

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** Reads a WAV file and returns [bars] loudness values (0..1) for drawing a real waveform. */
object WavPeaks {
    private const val MAX_BYTES = 48L * 1024 * 1024

    fun read(file: File, bars: Int): List<Float> {
        if (!file.isFile || bars <= 0) return emptyList()
        return try {
            RandomAccessFile(file, "r").use { raf -> readFrom(raf, bars) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readFrom(raf: RandomAccessFile, bars: Int): List<Float> {
        val head = ByteArray(12)
        raf.readFully(head)
        if (String(head, 0, 4, Charsets.US_ASCII) != "RIFF" || String(head, 8, 4, Charsets.US_ASCII) != "WAVE") return emptyList()
        var format = 1
        var channels = 1
        var bits = 16
        var dataStart = -1L
        var dataLength = 0L
        val chunkHeader = ByteArray(8)
        while (raf.filePointer + 8 <= raf.length()) {
            raf.readFully(chunkHeader)
            val id = String(chunkHeader, 0, 4, Charsets.US_ASCII)
            val size = ByteBuffer.wrap(chunkHeader, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
            val next = raf.filePointer + size + (size and 1L)
            when (id) {
                "fmt " -> {
                    val fmt = ByteArray(16)
                    raf.readFully(fmt)
                    val bb = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
                    format = bb.short.toInt() and 0xffff
                    channels = bb.short.toInt().coerceAtLeast(1)
                    bb.int; bb.int; bb.short
                    bits = bb.short.toInt()
                    raf.seek(next)
                }
                "data" -> {
                    dataStart = raf.filePointer
                    dataLength = minOf(size, raf.length() - dataStart)
                    break
                }
                else -> raf.seek(next)
            }
        }
        if (dataStart < 0 || bits !in setOf(8, 16, 24, 32)) return emptyList()
        val bytesPerSample = bits / 8
        val frameBytes = bytesPerSample * channels
        val usable = minOf(dataLength, MAX_BYTES) / frameBytes * frameBytes
        if (usable <= 0) return emptyList()
        val data = ByteArray(usable.toInt())
        raf.seek(dataStart)
        raf.readFully(data)
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val isFloat = format == 3 || (format == 0xFFFE && bits == 32)
        val frames = (usable / frameBytes).toInt()
        val out = FloatArray(bars)
        for (b in 0 until bars) {
            val start = (frames.toLong() * b / bars).toInt()
            val end = (frames.toLong() * (b + 1) / bars).toInt()
            if (end <= start) continue
            val step = maxOf(1, (end - start) / 2000)
            var sum = 0.0
            var count = 0
            var f = start
            while (f < end) {
                val v = sample(buffer, f * frameBytes, bits, isFloat)
                sum += v * v
                count++
                f += step
            }
            out[b] = sqrt(sum / count.coerceAtLeast(1)).toFloat()
        }
        val max = out.maxOrNull()?.takeIf { it > 1e-6f } ?: return List(bars) { 0.05f }
        return out.map { (it / max).coerceIn(0.05f, 1f) }
    }

    private fun sample(buffer: ByteBuffer, offset: Int, bits: Int, isFloat: Boolean): Double = when {
        isFloat -> buffer.getFloat(offset).toDouble()
        bits == 8 -> ((buffer.get(offset).toInt() and 0xff) - 128) / 128.0
        bits == 16 -> buffer.getShort(offset) / 32768.0
        bits == 24 -> {
            val v = (buffer.get(offset).toInt() and 0xff) or
                ((buffer.get(offset + 1).toInt() and 0xff) shl 8) or
                (buffer.get(offset + 2).toInt() shl 16)
            v / 8388608.0
        }
        else -> buffer.getInt(offset) / 2147483648.0
    }
}
