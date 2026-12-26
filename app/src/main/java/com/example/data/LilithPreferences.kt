package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lilithDataStore by preferencesDataStore(name = "lilith_prefs")

data class LilithSettings(
    val activeProviderId: String = "openrouter",
    val activeVaultAlias: String = "openrouter_free",
    val activeModelId: String = "meta-llama/llama-3.3-70b-instruct:free",
    val reasoningEffort: String = "LOW",
    val ttsEnabled: Boolean = false,
    val whisperMode: String = "AUTO",
    val voiceBlend: Float = 0.35f,
    val duplexEnabled: Boolean = false,
    val orbShape: String = "CIRCLE",
    val orbGlow: Float = 0.85f,
    val orbPulseSpeed: Float = 1.0f,
    val linkedModelsUri: String = "",
    val optDirectIo: Boolean = true,
    val optMlockNonPle: Boolean = true,
    val optMtpSpeculative: Boolean = true,
    val optCoreAffinity: Boolean = true,
    val adblockEnabled: Boolean = true,
    val scratchBufferText: String = "",
    val wizardCompleted: Boolean = false
)

class LilithPreferences(private val context: Context) {
    private object Keys {
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val ACTIVE_VAULT_ALIAS = stringPreferencesKey("active_vault_alias")
        val ACTIVE_MODEL = stringPreferencesKey("active_model")
        val REASONING_EFFORT = stringPreferencesKey("reasoning_effort")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val WHISPER_MODE = stringPreferencesKey("whisper_mode")
        val VOICE_BLEND = floatPreferencesKey("voice_blend")
        val DUPLEX_ENABLED = booleanPreferencesKey("duplex_enabled")
        val ORB_SHAPE = stringPreferencesKey("orb_shape")
        val ORB_GLOW = floatPreferencesKey("orb_glow")
        val ORB_PULSE_SPEED = floatPreferencesKey("orb_pulse_speed")
        val LINKED_MODELS_URI = stringPreferencesKey("linked_models_uri")
        val OPT_DIRECT_IO = booleanPreferencesKey("opt_direct_io")
        val OPT_MLOCK = booleanPreferencesKey("opt_mlock")
        val OPT_MTP = booleanPreferencesKey("opt_mtp")
        val OPT_AFFINITY = booleanPreferencesKey("opt_affinity")
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblock_enabled")
        val SCRATCH_BUFFER = stringPreferencesKey("scratch_buffer")
        val WIZARD_COMPLETED = booleanPreferencesKey("wizard_completed")
    }

    val settings: Flow<LilithSettings> = context.lilithDataStore.data.map { p ->
        LilithSettings(
            activeProviderId = p[Keys.ACTIVE_PROVIDER] ?: "openrouter",
            activeVaultAlias = p[Keys.ACTIVE_VAULT_ALIAS] ?: "openrouter_free",
            activeModelId = p[Keys.ACTIVE_MODEL] ?: "meta-llama/llama-3.3-70b-instruct:free",
            reasoningEffort = p[Keys.REASONING_EFFORT] ?: "LOW",
            ttsEnabled = p[Keys.TTS_ENABLED] ?: false,
            whisperMode = p[Keys.WHISPER_MODE] ?: "AUTO",
            voiceBlend = p[Keys.VOICE_BLEND] ?: 0.35f,
            duplexEnabled = p[Keys.DUPLEX_ENABLED] ?: false,
            orbShape = p[Keys.ORB_SHAPE] ?: "CIRCLE",
            orbGlow = p[Keys.ORB_GLOW] ?: 0.85f,
            orbPulseSpeed = p[Keys.ORB_PULSE_SPEED] ?: 1.0f,
            linkedModelsUri = p[Keys.LINKED_MODELS_URI] ?: "",
            optDirectIo = p[Keys.OPT_DIRECT_IO] ?: true,
            optMlockNonPle = p[Keys.OPT_MLOCK] ?: true,
            optMtpSpeculative = p[Keys.OPT_MTP] ?: true,
            optCoreAffinity = p[Keys.OPT_AFFINITY] ?: true,
            adblockEnabled = p[Keys.ADBLOCK_ENABLED] ?: true,
            scratchBufferText = p[Keys.SCRATCH_BUFFER] ?: "",
            wizardCompleted = p[Keys.WIZARD_COMPLETED] ?: false
        )
    }

    suspend fun updateProvider(providerId: String, alias: String, modelId: String) {
        context.lilithDataStore.edit {
            it[Keys.ACTIVE_PROVIDER] = providerId
            it[Keys.ACTIVE_VAULT_ALIAS] = alias
            it[Keys.ACTIVE_MODEL] = modelId
        }
    }

    suspend fun updateReasoningEffort(effort: String) {
        context.lilithDataStore.edit { it[Keys.REASONING_EFFORT] = effort }
    }

    suspend fun updateVoice(ttsEnabled: Boolean? = null, whisperMode: String? = null, blend: Float? = null, duplex: Boolean? = null) {
        context.lilithDataStore.edit {
            if (ttsEnabled != null) it[Keys.TTS_ENABLED] = ttsEnabled
            if (whisperMode != null) it[Keys.WHISPER_MODE] = whisperMode
            if (blend != null) it[Keys.VOICE_BLEND] = blend.coerceIn(0f, 1f)
            if (duplex != null) it[Keys.DUPLEX_ENABLED] = duplex
        }
    }

    suspend fun updateOrb(shape: String? = null, glow: Float? = null, pulseSpeed: Float? = null) {
        context.lilithDataStore.edit {
            if (shape != null) it[Keys.ORB_SHAPE] = shape
            if (glow != null) it[Keys.ORB_GLOW] = glow.coerceIn(0.2f, 1f)
            if (pulseSpeed != null) it[Keys.ORB_PULSE_SPEED] = pulseSpeed.coerceIn(0.4f, 2.5f)
        }
    }

    suspend fun updateLinkedModelsUri(uri: String) {
        context.lilithDataStore.edit { it[Keys.LINKED_MODELS_URI] = uri }
    }

    suspend fun updateOptimizations(directIo: Boolean? = null, mlock: Boolean? = null, mtp: Boolean? = null, affinity: Boolean? = null) {
        context.lilithDataStore.edit {
            if (directIo != null) it[Keys.OPT_DIRECT_IO] = directIo
            if (mlock != null) it[Keys.OPT_MLOCK] = mlock
            if (mtp != null) it[Keys.OPT_MTP] = mtp
            if (affinity != null) it[Keys.OPT_AFFINITY] = affinity
        }
    }

    suspend fun updateAdblock(enabled: Boolean) {
        context.lilithDataStore.edit { it[Keys.ADBLOCK_ENABLED] = enabled }
    }

    suspend fun updateScratch(text: String) {
        context.lilithDataStore.edit { it[Keys.SCRATCH_BUFFER] = text }
    }

    suspend fun setWizardCompleted(completed: Boolean) {
        context.lilithDataStore.edit { it[Keys.WIZARD_COMPLETED] = completed }
    }
}
