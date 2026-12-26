package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LilithApplication
import com.example.core.CloudCallResult
import com.example.core.ModelScanner
import com.example.core.OrbStatus
import com.example.core.TelemetryState
import com.example.data.BlueprintTaskEntity
import com.example.data.BotAgentEntity
import com.example.data.LilithSettings
import com.example.data.SkillEntity
import com.example.data.TileEntity
import com.example.overlay.FloatingOrbService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LilithViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LilithApplication
    val repo = app.repository
    val voiceEngine = app.voiceEngine

    val tiles = repo.tiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val messages = repo.messages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val vaultEntries = repo.vaultEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val snapshots = repo.snapshots.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val gotchas = repo.gotchas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val blueprintTasks = repo.blueprintTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val memoryEntries = repo.memoryEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val skills = repo.skills.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bots = repo.bots.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val modelBundles = repo.modelBundles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings = repo.preferences.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LilithSettings())
    val telemetry = TelemetryState.state

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    private val _inAppOrbMinimized = MutableStateFlow(false)
    val inAppOrbMinimized: StateFlow<Boolean> = _inAppOrbMinimized.asStateFlow()

    private val _isBusyChat = MutableStateFlow(false)
    val isBusyChat: StateFlow<Boolean> = _isBusyChat.asStateFlow()

    private val _isScanningModels = MutableStateFlow(false)
    val isScanningModels: StateFlow<Boolean> = _isScanningModels.asStateFlow()

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun showBanner(msg: String) {
        _toastBanner.value = msg
    }

    fun toggleMinimizeToOrb() {
        if (Settings.canDrawOverlays(app)) {
            runCatching {
                val intent = Intent(app, FloatingOrbService::class.java)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    app.startForegroundService(intent)
                } else {
                    app.startService(intent)
                }
                val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(home)
            }.onFailure {
                _inAppOrbMinimized.value = !_inAppOrbMinimized.value
            }
        } else {
            _inAppOrbMinimized.value = !_inAppOrbMinimized.value
        }
    }

    fun restoreFromInAppOrb() {
        _inAppOrbMinimized.value = false
    }

    fun moveTile(fromIndex: Int, toIndex: Int) {
        val current = tiles.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        viewModelScope.launch { repo.reorderTiles(current) }
    }

    fun createCustomTile(title: String, badge: String, route: String, accentHex: String, iconName: String) {
        viewModelScope.launch {
            repo.createCustomTile(title, badge, route, accentHex, iconName)
            _toastBanner.value = "Tile '$title' added to grid."
        }
    }

    fun deleteCustomTile(id: String) {
        viewModelScope.launch { repo.deleteCustomTile(id) }
    }

    fun sendChat(prompt: String) {
        if (prompt.isBlank() || _isBusyChat.value) return
        val cfg = settings.value
        viewModelScope.launch {
            _isBusyChat.value = true
            val res: CloudCallResult = repo.sendChatPrompt(
                prompt = prompt.trim(),
                providerId = cfg.activeProviderId,
                vaultAlias = cfg.activeVaultAlias,
                modelId = cfg.activeModelId,
                reasoningEffort = cfg.reasoningEffort
            )
            if (res.ok && cfg.ttsEnabled) {
                voiceEngine.speakWithProsody(res.content, cfg.voiceBlend, cfg.whisperMode)
            }
            _isBusyChat.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch { repo.clearChat() }
    }

    fun saveVaultKey(alias: String, providerId: String, label: String, secret: String) {
        if (alias.isBlank() || secret.isBlank()) return
        viewModelScope.launch {
            repo.captureSnapshot("Pre-Vault Update", "Save key alias $alias", settings.value.activeProviderId)
            repo.saveVaultKey(alias, providerId, label, secret)
            _toastBanner.value = "Alias '$alias' encrypted in Android Keystore vault."
        }
    }

    fun deleteVaultKey(alias: String) {
        viewModelScope.launch {
            repo.deleteVaultKey(alias)
            _toastBanner.value = "Alias '$alias' scrubbed."
        }
    }

    fun selectProvider(providerId: String, alias: String, modelId: String) {
        viewModelScope.launch {
            repo.preferences.updateProvider(providerId, alias, modelId)
            _toastBanner.value = "Active route: $providerId / $modelId"
        }
    }

    fun setReasoningEffort(effort: String) {
        viewModelScope.launch { repo.preferences.updateReasoningEffort(effort) }
    }

    fun updateVoice(ttsEnabled: Boolean? = null, whisperMode: String? = null, blend: Float? = null, duplex: Boolean? = null) {
        viewModelScope.launch {
            repo.preferences.updateVoice(ttsEnabled, whisperMode, blend, duplex)
            if (ttsEnabled != null) TelemetryState.setTtsEnabled(ttsEnabled)
        }
    }

    fun updateOrb(shape: String? = null, glow: Float? = null, pulseSpeed: Float? = null) {
        viewModelScope.launch { repo.preferences.updateOrb(shape, glow, pulseSpeed) }
    }

    fun scanModelFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanningModels.value = true
            TelemetryState.setStatus(OrbStatus.WORKING, "GGUF-SCAN")
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val bundles = ModelScanner.scanSafFolder(app, treeUri)
            repo.replaceModelBundles(bundles)
            repo.preferences.updateLinkedModelsUri(treeUri.toString())
            TelemetryState.setStatus(OrbStatus.IDLE, "IDLE")
            _isScanningModels.value = false
            _toastBanner.value = "Scanned ${bundles.size} GGUF bundle(s)."
        }
    }

    fun setActiveBundle(id: String) {
        viewModelScope.launch { repo.setActiveModelBundle(id) }
    }

    fun updateOptimizations(directIo: Boolean? = null, mlock: Boolean? = null, mtp: Boolean? = null, affinity: Boolean? = null) {
        viewModelScope.launch { repo.preferences.updateOptimizations(directIo, mlock, mtp, affinity) }
    }

    fun captureSnapshot(label: String, reason: String) {
        viewModelScope.launch {
            repo.captureSnapshot(label, reason, settings.value.activeProviderId)
            _toastBanner.value = "Snapshot '$label' saved."
        }
    }

    fun rollbackSnapshot(id: Long) {
        viewModelScope.launch {
            val ok = repo.rollbackToSnapshot(id)
            _toastBanner.value = if (ok) "Rolled back tile layout & state." else "Rollback failed."
        }
    }

    fun clearGotchas() {
        viewModelScope.launch { repo.clearGotchas() }
    }

    fun saveBlueprintTask(task: BlueprintTaskEntity) {
        viewModelScope.launch { repo.upsertBlueprintTask(task) }
    }

    fun deleteBlueprintTask(id: Long) {
        viewModelScope.launch { repo.deleteBlueprintTask(id) }
    }

    fun addMemory(tier: String, title: String, content: String, source: String) {
        viewModelScope.launch {
            repo.addMemory(tier, title, content, source)
            _toastBanner.value = "Memory stored in $tier tier."
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repo.deleteMemory(id) }
    }

    fun consolidateMemory() {
        viewModelScope.launch {
            TelemetryState.setStatus(OrbStatus.WORKING, "HIPPOCAMPUS")
            val n = repo.consolidateHippocampus()
            TelemetryState.setStatus(OrbStatus.IDLE, "IDLE")
            _toastBanner.value = "Consolidated $n unique entr(ies) to Long-Term."
        }
    }

    fun saveSkill(skill: SkillEntity) {
        viewModelScope.launch { repo.upsertSkill(skill) }
    }

    fun deleteSkill(id: String) {
        viewModelScope.launch { repo.deleteSkill(id) }
    }

    fun saveBot(bot: BotAgentEntity) {
        viewModelScope.launch {
            repo.upsertBot(bot)
            _toastBanner.value = "Agent '${bot.name}' saved."
        }
    }

    fun deleteBot(id: Long) {
        viewModelScope.launch { repo.deleteBot(id) }
    }

    fun setAdblock(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.updateAdblock(enabled) }
    }

    fun saveScratch(text: String) {
        viewModelScope.launch { repo.preferences.updateScratch(text) }
    }

    fun completeWizard() {
        viewModelScope.launch { repo.preferences.setWizardCompleted(true) }
    }

    fun resetDashboardTiles() {
        viewModelScope.launch {
            repo.reorderTiles(com.example.data.LilithDefaults.defaultTiles)
            _toastBanner.value = "Dashboard tiles reset to default 21."
        }
    }

    override fun onCleared() {
        voiceEngine.shutdown()
        super.onCleared()
    }
}
