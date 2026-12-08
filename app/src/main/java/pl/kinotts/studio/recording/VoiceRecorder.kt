package pl.kinotts.studio.recording

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Records mono 16-bit PCM from the microphone straight into a WAV file.
 * Nothing leaves the device; the file is later decoded by AudioAnalyzer like any imported sample.
 */
class VoiceRecorder(private val outDir: File) {
    @Volatile private var running = false
    private var thread: Thread? = null
    private var target: File? = null

    val isRecording: Boolean get() = running

    /** Starts recording. [onLevel] gets a 0..1 peak level about 20 times per second (worker thread). */
    @SuppressLint("MissingPermission") // the caller requests RECORD_AUDIO before calling start()
    fun start(onLevel: (Float) -> Unit, onError: (Throwable) -> Unit): File {
        check(!running) { "Nagrywanie już trwa" }
        check(outDir.mkdirs() || outDir.isDirectory) { "Nie można utworzyć katalogu nagrań" }
        val file = File(outDir, "recording_${System.currentTimeMillis()}.wav")
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(minBuffer > 0) { "Mikrofon nie obsługuje formatu 44,1 kHz mono" }
        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer, SAMPLE_RATE / 5 * 2)
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            error("Nie udało się uruchomić mikrofonu")
        }
        running = true
        target = file
        thread = Thread({
            try {
                RandomAccessFile(file, "rw").use { raf ->
                    raf.setLength(0)
                    raf.write(ByteArray(44))
                    record.startRecording()
                    val chunk = ShortArray(SAMPLE_RATE / 20)
                    val bytes = ByteArray(chunk.size * 2)
                    var dataBytes = 0L
                    while (running) {
                        val read = record.read(chunk, 0, chunk.size)
                        if (read <= 0) continue
                        var peak = 0
                        for (i in 0 until read) {
                            val s = chunk[i].toInt()
                            val a = abs(s)
                            if (a > peak) peak = a
                            bytes[2 * i] = (s and 0xff).toByte()
                            bytes[2 * i + 1] = ((s shr 8) and 0xff).toByte()
                        }
                        raf.write(bytes, 0, read * 2)
                        dataBytes += read * 2
                        onLevel((peak / 32768f).coerceIn(0f, 1f))
                    }
                    runCatching { record.stop() }
                    raf.seek(0)
                    raf.write(wavHeader(dataBytes, SAMPLE_RATE))
                }
            } catch (t: Throwable) {
                running = false
                onError(t)
            } finally {
                record.release()
            }
        }, "KinoTTS-recorder")
        thread?.start()
        return file
    }

    /** Stops and waits for the WAV header to be written. Call off the main thread. */
    fun stop(): File? {
        running = false
        thread?.join(3000)
        thread = null
        return target
    }

    /** Non-blocking stop, e.g. when the screen is disposed. */
    fun requestStop() {
        running = false
    }

    private fun wavHeader(dataBytes: Long, sampleRate: Int): ByteArray {
        val size = dataBytes.coerceAtMost(Int.MAX_VALUE.toLong() - 36).toInt()
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII)); putInt(36 + size)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII)); putInt(16)
            putShort(1); putShort(1); putInt(sampleRate); putInt(sampleRate * 2)
            putShort(2); putShort(16)
            put("data".toByteArray(Charsets.US_ASCII)); putInt(size)
        }.array()
    }

    companion object {
        const val SAMPLE_RATE = 44_100
    }
}
