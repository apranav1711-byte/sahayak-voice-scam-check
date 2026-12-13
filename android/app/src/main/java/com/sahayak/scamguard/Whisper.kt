package com.sahayak.scamguard

import android.content.Context
import android.media.*
import com.k2fsa.sherpa.onnx.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors


object Whisper {
    private val worker = Executors.newSingleThreadExecutor()

    private fun decode(ctx: Context, language: String, samples: FloatArray): String {
        val model = OfflineModelConfig(
            whisper = OfflineWhisperModelConfig("tiny-encoder.int8.onnx","tiny-decoder.int8.onnx", language),
            tokens = "tiny-tokens.txt", numThreads = 2, modelType = "whisper"
        )
        val engine = OfflineRecognizer(ctx.assets, OfflineRecognizerConfig(modelConfig=model))
        try {
            val stream = engine.createStream()
            try {
                stream.acceptWaveform(samples,16000)
                engine.decode(stream)
                return engine.getResult(stream).text.trim()
            } finally { stream.release() }
        } finally { engine.release() }
    }

    fun importAudio(ctx:Context, uri:android.net.Uri, language:String, done:(String)->Unit) {
        worker.execute {
            done(runCatching {
                val pcm=Recording.read(ctx,uri)
                (pcm.indices step 320000).joinToString(" ") { start ->
                    decode(ctx,language,pcm.copyOfRange(start,minOf(start+320000,pcm.size)))
                }
            }.getOrDefault(""))
        }
    }

    fun sample(ctx: Context, done: (String)->Unit) {
        worker.execute {
            done(runCatching {
                val raw = ctx.assets.open("sample.pcm").use { it.readBytes() }
                val buffer = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
                val window=MicWindow()
                val frame=ShortArray(1600)
                val clips=mutableListOf<FloatArray>()
                while(buffer.remaining()>=2) {
                    val size=minOf(frame.size,buffer.remaining()/2)
                    repeat(size){ frame[it]=buffer.short }
                    if(window.append(frame,size))window.take()?.let { clips.add(it) }
                }
                window.take()?.let { clips.add(it) }
                clips.joinToString(" "){ decode(ctx,"en",it) }
            }.getOrDefault(""))
        }
    }

    fun recognize(ctx:Context,language:String,pcm:FloatArray,cancelled:()->Boolean,done:(String)->Unit) {
        worker.execute {
            if(cancelled()) return@execute
            val text=runCatching { decode(ctx,language,pcm) }.getOrDefault("")
            if(!cancelled()) done(text)
        }
    }
}
