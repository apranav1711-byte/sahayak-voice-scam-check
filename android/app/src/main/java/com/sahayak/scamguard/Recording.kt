package com.sahayak.scamguard

import android.content.Context
import android.media.*
import android.net.Uri
import java.nio.ByteOrder

/** Decode the first minute of a user-selected audio track into 16 kHz mono. */
object Recording {
    fun read(ctx:Context, uri:Uri): FloatArray {
        val extractor=MediaExtractor()
        var codec:MediaCodec?=null
        try {
            extractor.setDataSource(ctx,uri,null)
            val index=(0 until extractor.trackCount).first {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true
            }
            extractor.selectTrack(index)
            val format=extractor.getTrackFormat(index)
            val decoder=MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec=decoder
            decoder.configure(format,null,null,0)
            decoder.start()
            val output=FloatArray(16000*60)
            var count=0
            var phase=0
            val info=MediaCodec.BufferInfo()
            var end=false
            val deadline=android.os.SystemClock.elapsedRealtime()+30000
            while(count<output.size) {
                check(android.os.SystemClock.elapsedRealtime()<deadline)
                val i=if(end) -1 else decoder.dequeueInputBuffer(10000)
                if(i>=0) {
                    val n=extractor.readSampleData(decoder.getInputBuffer(i)!!,0)
                    end=n<0
                    decoder.queueInputBuffer(i,0,maxOf(n,0),maxOf(0L,extractor.sampleTime),
                        if(end) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                    if(!end) extractor.advance()
                }
                val j=decoder.dequeueOutputBuffer(info,10000)
                if(j<0) continue
                val fmt=decoder.outputFormat
                val rate=fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                val channels=fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                require(rate in 8000..192000 && channels in 1..8)
                require(!fmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                    fmt.getInteger(MediaFormat.KEY_PCM_ENCODING)==AudioFormat.ENCODING_PCM_16BIT)
                val data=decoder.getOutputBuffer(j)!!.order(ByteOrder.nativeOrder())
                while(data.remaining()>=channels*2 && count<output.size) {
                    var value=0
                    repeat(channels) { value+=data.short.toInt() }
                    phase+=16000
                    while(phase>=rate && count<output.size) {
                        output[count++]=value/(32768f*channels)
                        phase-=rate
                    }
                }
                decoder.releaseOutputBuffer(j,false)
                if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0) break
            }
            return output.copyOf(count)
        } finally { codec?.release(); extractor.release() }
    }
}
