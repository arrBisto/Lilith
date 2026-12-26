package com.example.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class OrbStatus(val label: String) {
    IDLE("IDLE"),
    WORKING("WORK"),
    SPEAKING("SPEAK")
}

data class TelemetrySnapshot(
    val tokensPerSec: Double = 0.0,
    val totalTokens: Long = 0L,
    val status: OrbStatus = OrbStatus.IDLE,
    val activeFiber: String = "IDLE",
    val speechBubbleText: String = "",
    val ttsEnabled: Boolean = false,
    val isWhisperDetected: Boolean = false,
    val inputDb: Float = -60f,
    val avatarVersion: Long = 0L,
    val adblockBlockedCount: Int = 0,
    val adblockLastMicros: Long = 0L
) {
    fun formatBarText(): String =
        String.format(Locale.US, "%.1f t/s · %d TOK · %s", tokensPerSec, totalTokens, status.label)
}

object TelemetryState {
    private val _state = MutableStateFlow(TelemetrySnapshot())
    val state: StateFlow<TelemetrySnapshot> = _state.asStateFlow()

    fun setStatus(status: OrbStatus, fiber: String = status.label) {
        _state.update { it.copy(status = status, activeFiber = fiber) }
    }

    fun recordGeneration(tokens: Int, elapsedMs: Long) {
        val sec = (elapsedMs.coerceAtLeast(1L)).toDouble() / 1000.0
        val tps = tokens.toDouble() / sec
        _state.update {
            it.copy(
                tokensPerSec = tps,
                totalTokens = it.totalTokens + tokens.coerceAtLeast(0),
                status = OrbStatus.IDLE,
                activeFiber = "IDLE"
            )
        }
    }

    fun setSpeechBubble(text: String) {
        _state.update { it.copy(speechBubbleText = text) }
    }

    fun setTtsEnabled(enabled: Boolean) {
        _state.update { it.copy(ttsEnabled = enabled) }
    }

    fun updateAudioLevel(db: Float, whisper: Boolean) {
        _state.update { it.copy(inputDb = db, isWhisperDetected = whisper) }
    }

    fun bumpAvatarVersion() {
        _state.update { it.copy(avatarVersion = System.currentTimeMillis()) }
    }

    fun recordAdblockHit(micros: Long) {
        _state.update {
            it.copy(
                adblockBlockedCount = it.adblockBlockedCount + 1,
                adblockLastMicros = micros
            )
        }
    }
}
