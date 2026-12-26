package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.log10
import kotlin.math.sqrt

data class ProsodySegment(
    val text: String,
    val pitch: Float,
    val rate: Float,
    val pauseBeforeMs: Long
)

object ProsodyParser {
    fun parse(input: String, voiceBlend: Float, whisper: Boolean): List<ProsodySegment> {
        val basePitch = (0.95f + voiceBlend * 0.25f) * (if (whisper) 0.88f else 1.0f)
        val baseRate = if (whisper) 0.84f else 0.98f

        val tokens = Regex("\\[(sigh|laugh|gasp|hesitate)\\]", RegexOption.IGNORE_CASE)
        val parts = mutableListOf<ProsodySegment>()
        var cursor = 0
        for (m in tokens.findAll(input)) {
            if (m.range.first > cursor) {
                val chunk = input.substring(cursor, m.range.first).trim()
                if (chunk.isNotEmpty()) {
                    parts.add(ProsodySegment(chunk, basePitch, baseRate, 0L))
                }
            }
            when (m.groupValues[1].lowercase()) {
                "sigh" -> parts.add(ProsodySegment("hhhaah", basePitch * 0.82f, 0.72f, 180L))
                "laugh" -> parts.add(ProsodySegment("heh heh", basePitch * 1.16f, 1.14f, 100L))
                "gasp" -> parts.add(ProsodySegment("ah", basePitch * 1.28f, 1.2f, 90L))
                "hesitate" -> parts.add(ProsodySegment("err...", basePitch * 0.92f, 0.78f, 240L))
            }
            cursor = m.range.last + 1
        }
        if (cursor < input.length) {
            val tail = input.substring(cursor).trim()
            if (tail.isNotEmpty()) {
                val clean = tail
                    .replace("...", ", ")
                    .replace("—", ", ")
                parts.add(ProsodySegment(clean, basePitch, baseRate, 0L))
            }
        }
        return if (parts.isEmpty()) listOf(ProsodySegment(input, basePitch, baseRate, 0L)) else parts
    }
}

class VoiceEngine(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var meterJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    fun initTts() {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        TelemetryState.setStatus(OrbStatus.SPEAKING, "KOKORO-TTS")
                    }

                    override fun onDone(utteranceId: String?) {
                        TelemetryState.setStatus(OrbStatus.IDLE, "IDLE")
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        TelemetryState.setStatus(OrbStatus.IDLE, "IDLE")
                    }
                })
            }
        }
    }

    fun speakWithProsody(text: String, voiceBlend: Float, whisperMode: String) {
        initTts()
        if (!ttsReady) return
        val whisper = whisperMode == "FORCE" ||
            (whisperMode == "AUTO" && TelemetryState.state.value.isWhisperDetected)
        val segments = ProsodyParser.parse(text, voiceBlend, whisper)
        val volume = if (whisper) 0.45f else 1.0f
        segments.forEachIndexed { idx, seg ->
            if (seg.pauseBeforeMs > 0L) {
                tts?.playSilentUtterance(seg.pauseBeforeMs, if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, "sil_$idx")
            }
            tts?.setPitch(seg.pitch)
            tts?.setSpeechRate(seg.rate)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
            }
            val mode = if (idx == 0 && seg.pauseBeforeMs == 0L) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(seg.text, mode, params, "seg_$idx")
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        TelemetryState.setStatus(OrbStatus.IDLE, "IDLE")
    }

    @SuppressLint("MissingPermission")
    fun startDbMonitor(whisperMode: String) {
        if (meterJob?.isActive == true) return
        meterJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull() ?: return@launch

            val buffer = ShortArray(minBuf / 2)
            try {
                recorder.startRecording()
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) {
                            val sample = buffer[i].toDouble()
                            sum += sample * sample
                        }
                        val rms = sqrt(sum / read).coerceAtLeast(1.0)
                        val db = (20.0 * log10(rms / 32768.0)).toFloat().coerceIn(-70f, 0f)
                        val whisper = when (whisperMode) {
                            "FORCE" -> true
                            "NORMAL" -> false
                            else -> db in -52f..-30f
                        }
                        TelemetryState.updateAudioLevel(db, whisper)
                    }
                    delay(120)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
    }

    fun stopDbMonitor() {
        meterJob?.cancel()
        meterJob = null
    }

    fun shutdown() {
        stopDbMonitor()
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }
}
