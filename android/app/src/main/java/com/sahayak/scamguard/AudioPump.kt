package com.sahayak.scamguard

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import java.io.IOException
import java.io.OutputStream
import kotlin.math.max

/**
 * Captures the mic ourselves (VOICE_RECOGNITION mode, the one Android keeps open during a call when the
 * accessibility service is on) and feeds the sound to the speech recognizer through a pipe. That way the
 * recognizer never has to open the mic, which is the part Android silences during a call.
 */
class AudioPump(private val debugFile: java.io.File? = null) {
    @Volatile private var out: OutputStream? = null
    @Volatile private var running = false

    /** Point the sound at a new recognizer session (or null to just drop it). Closing the old pipe ends that session. */
    fun attach(stream: OutputStream?) {
        val old = out
        out = stream
        try { old?.close() } catch (_: IOException) {}
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun start() {
        if (running) return
        running = true
        Thread {
            val rate = 16000
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = try {
                AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, max(min, 8192))
            } catch (e: Exception) { Log.w("Sahayak", "pump: cannot open mic: $e"); running = false; return@Thread }
            if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); running = false; return@Thread }
            rec.startRecording()
            val shorts = ShortArray(1600)
            val bytes = ByteArray(shorts.size * 2)
            // Debug: keep a copy of what the phone really hears during the call (raw, before the volume boost).
            val dbg = try { debugFile?.let { java.io.FileOutputStream(it, false) } } catch (_: Exception) { null }
            var saved = 0
            while (running) {
                val n = rec.read(shorts, 0, shorts.size)
                if (n <= 0) continue
                if (dbg != null && saved < 16000 * 2 * 90) {   // at most ~90 seconds
                    for (i in 0 until n) { dbg.write(shorts[i].toInt() and 0xFF); dbg.write(shorts[i].toInt() shr 8) }
                    saved += n * 2
                }
                for (i in 0 until n) {                       // 16-bit little-endian PCM, boosted x4 (quiet speaker audio)
                    val v = (shorts[i] * GAIN).coerceIn(-32768, 32767)
                    bytes[2 * i] = (v and 0xFF).toByte()
                    bytes[2 * i + 1] = (v shr 8).toByte()
                }
                val o = out ?: continue
                try { o.write(bytes, 0, n * 2); o.flush() } catch (_: IOException) { attach(null) }
            }
            try { dbg?.close() } catch (_: Exception) {}
            try { rec.stop() } catch (_: Exception) {}
            rec.release()
        }.start()
    }

    private companion object { const val GAIN = 4 }

    fun stop() { running = false; attach(null) }
}
