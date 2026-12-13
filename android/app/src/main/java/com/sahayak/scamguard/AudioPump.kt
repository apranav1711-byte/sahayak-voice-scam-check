package com.sahayak.scamguard

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock

/** A tap starts one bounded session. Only speech segments go to the local decoder. */
internal class AudioPump(
    private val continuous:Boolean,
    private val level:(Int)->Unit,
    private val clip:(FloatArray)->Unit,
    private val end:(String)->Unit
) {
    @Volatile private var stopped=false
    fun stop() { stopped=true }

    @android.annotation.SuppressLint("MissingPermission")
    fun start() {
        Thread({
            val deadline=SystemClock.elapsedRealtime()+if(continuous)30000L else 10000L
            val frame=ShortArray(1600)
            val mono=AudioFormat.CHANNEL_IN_MONO
            val pcm=AudioFormat.ENCODING_PCM_16BIT
            var reason="micBlocked"
            var sent=false
            for(source in listOf(MediaRecorder.AudioSource.MIC, MediaRecorder.AudioSource.VOICE_RECOGNITION)) {
                if(stopped || sent || SystemClock.elapsedRealtime()>=deadline) break
                val window=MicWindow()
                var recorder:AudioRecord?=null
                try {
                    val rec=AudioRecord(source,16000,mono,pcm,maxOf(8192,AudioRecord.getMinBufferSize(16000,mono,pcm)))
                    recorder=rec
                    check(rec.state==AudioRecord.STATE_INITIALIZED)
                    rec.startRecording()
                    check(rec.recordingState==AudioRecord.RECORDSTATE_RECORDING)
                    var silenced=false
                    while(!stopped && SystemClock.elapsedRealtime()<deadline) {
                        val n=rec.read(frame,0,frame.size)
                        check(n>0)
                        val ready=window.append(frame,n)
                        level(window.level)
                        if(window.elapsed>=32000 && window.peak<8 && !sent) {
                            silenced=Build.VERSION.SDK_INT>=29 && rec.activeRecordingConfiguration?.isClientSilenced==true
                            if(silenced || source==MediaRecorder.AudioSource.MIC) break
                        }
                        if(ready) {
                            val data=window.take() ?: continue
                            sent=true
                            clip(data)
                            if(!continuous) break
                        }
                    }
                    if(!stopped && (continuous || !sent)) window.take()?.let { sent=true;clip(it) }
                    reason=when {
                        sent -> "retry"
                        silenced || window.peak<8 -> "micBlocked"
                        else -> "quietMic"
                    }
                } catch (_:Exception) { reason="micBlocked" }
                finally { recorder?.release() }
            }
            if(!stopped)end(reason)
        },"SahayakMic").start()
    }
}
