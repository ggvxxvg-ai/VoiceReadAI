package com.voiceread.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class SherpaTtsEngine(private val context: Context) {

    private var tts: OfflineTts? = null
    private var audioTrack: AudioTrack? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val isStopped = AtomicBoolean(false)
    private var currentIsFemale: Boolean? = null

    fun loadModel(isFemale: Boolean, onReady: () -> Unit = {}) {
        if (currentIsFemale == isFemale && tts != null) {
            onReady()
            return
        }
        executor.execute {
            stop()
            tts?.release()
            tts = null

            val folder = if (isFemale) "female" else "male"
            val modelFile = if (isFemale) {
                "hi_IN-priyamvada-medium.onnx"
            } else {
                "hi_IN-pratham-medium.onnx"
            }

            val config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = "$folder/$modelFile",
                        tokens = "$folder/tokens.txt",
                        dataDir = "$folder/espeak-ng-data"
                    ),
                    numThreads = 2,
                    debug = false
                )
            )

            tts = OfflineTts(assetManager = context.assets, config = config)
            currentIsFemale = isFemale
            onReady()
        }
    }

    fun speakChunks(sentences: List<String>, speed: Float) {
        stop()
        isStopped.set(false)

        executor.execute {
            val engine = tts ?: return@execute
            val sampleRate = engine.sampleRate()
            initAudioTrack(sampleRate)

            for (sentence in sentences) {
                if (isStopped.get()) break
                if (sentence.isBlank()) continue

                val audio = engine.generate(text = sentence, sid = 0, speed = speed)
                if (isStopped.get()) break

                if (audio.samples.isNotEmpty()) {
                    audioTrack?.write(
                        audio.samples,
                        0,
                        audio.samples.size,
                        AudioTrack.WRITE_BLOCKING
                    )
                }
            }
        }
    }

    private fun initAudioTrack(sampleRate: Int) {
        releaseAudioTrack()
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT
        )

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack?.play()
    }

    fun stop() {
        isStopped.set(true)
        try {
            audioTrack?.pause()
            audioTrack?.flush()
        } catch (_: Exception) {
        }
    }

    private fun releaseAudioTrack() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    fun shutdown() {
        stop()
        executor.shutdownNow()
        releaseAudioTrack()
        tts?.release()
        tts = null
    }
}
