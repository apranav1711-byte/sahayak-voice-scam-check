package com.sahayak.scamguard

import kotlin.math.abs
import kotlin.math.sqrt

/** 16 kHz mono, up to 100 ms per update. Keep a little leading silence. */
internal class MicWindow {
    private val samples = ShortArray(16000*8)
    private var size=0
    private var lastSpeech=0
    private var voiced=0
    var elapsed=0
        private set
    var peak=0
        private set
    var level=0
        private set

    fun append(frame:ShortArray,n:Int):Boolean {
        require(n in 1..1600 && n<=frame.size)
        var energy=0.0
        for(i in 0 until n) {
            val value=frame[i].toInt()
            peak=maxOf(peak,abs(value))
            energy+=value*value
        }
        level=sqrt(energy/n).toInt()
        elapsed+=n
        frame.copyInto(samples,size,0,n)
        size+=n
        if(level>=42) { voiced+=n;lastSpeech=size }
        if(lastSpeech==0 && size>6400) {
            samples.copyInto(samples,0,size-6400,size)
            size=6400
        }
        return size>=samples.size-1600 || (lastSpeech>0 && size-lastSpeech>=16000)
    }

    fun take():FloatArray? {
        val result=if(voiced<2400) null else {
            var max=1
            for(i in 0 until size) max=maxOf(max,abs(samples[i].toInt()))
            val gain=(22000f/max).coerceIn(1f,16f)/32768f
            FloatArray(size){ samples[it]*gain }
        }
        size=0;lastSpeech=0;voiced=0
        return result
    }
}
