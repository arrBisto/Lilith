package com.example.data

import android.content.Context
import com.example.core.BlindVaultCrypto
import com.example.core.CloudApiClient
import com.example.core.CloudCallResult
import com.example.core.CloudProviders
import com.example.core.MemoryEngine
import com.example.core.OrbStatus
import com.example.core.TelemetryState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LilithRepository(
    private val context: Context,
    private val dao: LilithDao,
    val preferences: LilithPreferences,
    val cloudClient: CloudApiClient
) {
    val workspaceDir: File = File(context.filesDir, "workspace").apply { mkdirs() }
    val avatarFile: File = File(context.filesDir, "avatar_orb.png")

    val tiles: Flow<List<TileEntity>> = dao.observeTiles()
    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val vaultEntries: Flow<List<VaultEntryEntity>> = dao.observeVaultEntries()
    val snapshots: Flow<List<SnapshotEntity>> = dao.observeSnapshots()
    val gotchas: Flow<List<GotchaEntity>> = dao.observeGotchas()
    val blueprintTasks: Flow<List<BlueprintTaskEntity>> = dao.observeBlueprintTasks()
    val memoryEntries: Flow<List<MemoryEntryEntity>> = dao.observeMemoryEntries()
    val skills: Flow<List<SkillEntity>> = dao.observeSkills()
    val bots: Flow<List<BotAgentEntity>> = dao.observeBots()
    val modelBundles: Flow<List<ModelBundleEntity>> = dao.observeModelBundles()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.countTiles() == 0) {
            dao.upsertTiles(LilithDefaults.defaultTiles)
        }
        if (dao.countBlueprintTasks() == 0) {
            dao.upsertBlueprintTasks(LilithDefaults.defaultBlueprintTasks)
        }
        if (dao.countSkills() == 0) {
            dao.upsertSkills(LilithDefaults.defaultSkills)
        }
        if (workspaceDir.listFiles().isNullOrEmpty()) {
            File(workspaceDir, "main.cpp").writeText(
                "// LILITH Native Workspace Seed\n#include <cstdint>\n\nextern \"C\" int32_t lilith_ping() {\n    return 0;\n}\n"
            )
            File(workspaceDir, "kernel.md").writeText(
                "# SLOT_1_KERNEL\n- Zero-fluff execution discipline\n- Single heavy fiber active\n- Blind vault alias dispatch only\n"
            )
        }
    }

    suspend fun reorderTiles(ordered: List<TileEntity>) {
        val updated = ordered.mapIndexed { idx, tile -> tile.copy(sortOrder = idx) }
        dao.upsertTiles(updated)
    }

    suspend fun createCustomTile(title: String, badge: String, route: String, accentHex: String, iconName: String) {
        val existing = dao.getTilesSnapshot()
        val id = "custom_${System.currentTimeMillis()}"
        dao.upsertTile(
            TileEntity(
                id = id,
                title = title.trim().uppercase().take(12),
                badge = badge.trim().uppercase().take(9),
                route = route,
                iconName = iconName,
                accentHex = accentHex,
                sortOrder = existing.size,
                isCustom = true
            )
        )
    }

    suspend fun deleteCustomTile(id: String) = dao.deleteCustomTile(id)

    suspend fun saveVaultKey(alias: String, providerId: String, displayLabel: String, rawSecret: String) {
        val encrypted = BlindVaultCrypto.encrypt(rawSecret)
        dao.upsertVaultEntry(
            VaultEntryEntity(
                alias = alias.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_"),
                providerId = providerId,
                displayLabel = displayLabel.ifBlank { alias },
                encryptedPayloadBase64 = encrypted.ciphertextBase64,
                ivBase64 = encrypted.ivBase64,
                lastFourHint = encrypted.lastFourHint
            )
        )
    }

    suspend fun deleteVaultKey(alias: String) = dao.deleteVaultEntry(alias)

    suspend fun sendChatPrompt(
        prompt: String,
        providerId: String,
        vaultAlias: String,
        modelId: String,
        reasoningEffort: String
    ): CloudCallResult {
        dao.insertMessage(
            ChatMessageEntity(
                role = "user",
                content = prompt,
                providerLabel = "LOCAL",
                reasoningEffort = reasoningEffort,
                tokenCount = prompt.split(Regex("\\s+")).size,
                latencyMs = 0L
            )
        )
        TelemetryState.setStatus(OrbStatus.WORKING, "DISPATCH")

        val entry = dao.getVaultEntry(vaultAlias) ?: dao.getVaultEntryByProvider(providerId)
        val provider = CloudProviders.byId(providerId)

        if (entry == null) {
            TelemetryState.setStatus(OrbStatus.IDLE, "IDLE")
            val msg = "No API key stored in VAULT for alias '$vaultAlias' (${provider.name}). Add your key in the VAULT tile or link a local GGUF folder in MODELS."
            dao.insertMessage(
                ChatMessageEntity(
                    role = "system",
                    content = msg,
                    providerLabel = "VAULT-GATE",
                    reasoningEffort = reasoningEffort,
                    tokenCount = 0,
                    latencyMs = 0L
                )
            )
            return CloudCallResult(false, msg, 0, 0L)
        }

        val activeSkills = dao.observeSkills()
        val systemPrompt = "You are LILITH, a concise, sharp systems assistant running inside an OLED Android workspace. Reasoning effort: $reasoningEffort. Never ask for or print raw API keys."
        val result = cloudClient.dispatchWithVaultedKey(
            provider = provider,
            modelId = modelId,
            systemPrompt = systemPrompt,
            userPrompt = prompt,
            reasoningEffort = reasoningEffort,
            encryptedPayloadBase64 = entry.encryptedPayloadBase64,
            ivBase64 = entry.ivBase64
        )

        TelemetryState.setStatus(OrbStatus.SPEAKING, provider.name.uppercase())
        TelemetryState.setSpeechBubble(result.content.take(180))
        TelemetryState.recordGeneration(result.tokensEstimated, result.latencyMs)

        dao.insertMessage(
            ChatMessageEntity(
                role = if (result.ok) "assistant" else "system",
                content = result.content,
                providerLabel = "${provider.name} · $modelId",
                reasoningEffort = reasoningEffort,
                tokenCount = result.tokensEstimated,
                latencyMs = result.latencyMs
            )
        )
        addMemory("SHORT", "Chat Turn", prompt.take(160), "CHAT")
        return result
    }

    suspend fun clearChat() = dao.clearMessages()

    suspend fun captureSnapshot(label: String, reason: String, activeProvider: String): Long = withContext(Dispatchers.IO) {
        val tilesList = dao.getTilesSnapshot()
        val tilesArray = JSONArray()
        tilesList.forEach { t ->
            tilesArray.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("badge", t.badge)
                    .put("route", t.route)
                    .put("iconName", t.iconName)
                    .put("accentHex", t.accentHex)
                    .put("sortOrder", t.sortOrder)
                    .put("isCustom", t.isCustom)
            )
        }
        val manifest = workspaceDir.listFiles()
            ?.sortedBy { it.name }
            ?.joinToString("\n") { "${it.name}:${it.length()}" }
            .orEmpty()
        val raw = "${tilesArray}|$manifest|$activeProvider|$reason"
        val id = dao.insertSnapshot(
            SnapshotEntity(
                label = label,
                reason = reason,
                sha256 = MemoryEngine.sha256Hex(raw).take(16),
                tilesJson = tilesArray.toString(),
                workspaceManifest = manifest,
                activeProvider = activeProvider
            )
        )
        dao.pruneSnapshots()
        id
    }

    suspend fun rollbackToSnapshot(snapshotId: Long): Boolean = withContext(Dispatchers.IO) {
        val snap = dao.getSnapshot(snapshotId) ?: return@withContext false
        runCatching {
            val arr = JSONArray(snap.tilesJson)
            val restored = mutableListOf<TileEntity>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                restored.add(
                    TileEntity(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        badge = o.getString("badge"),
                        route = o.getString("route"),
                        iconName = o.getString("iconName"),
                        accentHex = o.getString("accentHex"),
                        sortOrder = o.getInt("sortOrder"),
                        isCustom = o.optBoolean("isCustom", false)
                    )
                )
            }
            if (restored.isNotEmpty()) {
                dao.upsertTiles(restored)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun logGotcha(source: String, summary: String, backtrace: String, activeContext: String = "") {
        dao.insertGotcha(
            GotchaEntity(
                signatureHex = MemoryEngine.computeSimHashHex("$source $summary $backtrace"),
                source = source,
                summary = summary.take(200),
                backtrace = backtrace.take(2000),
                activeContext = activeContext
            )
        )
    }

    suspend fun clearGotchas() = dao.clearGotchas()

    suspend fun upsertBlueprintTask(task: BlueprintTaskEntity) = dao.upsertBlueprintTask(task)

    suspend fun deleteBlueprintTask(id: Long) = dao.deleteBlueprintTask(id)

    suspend fun addMemory(tier: String, title: String, content: String, source: String) {
        val hash = MemoryEngine.computeSimHashHex("$title $content")
        dao.insertMemoryEntry(
            MemoryEntryEntity(
                tier = tier,
                title = title.trim().ifBlank { "Untitled" },
                content = content.trim(),
                source = source,
                simHashHex = hash
            )
        )
    }

    suspend fun deleteMemory(id: Long) = dao.deleteMemoryEntry(id)

    suspend fun consolidateHippocampus(): Int = withContext(Dispatchers.IO) {
        val all = dao.getMemoryEntriesSnapshot()
        val shortTerm = all.filter { it.tier == "SHORT" }
        var promoted = 0
        val existingLong = all.filter { it.tier == "LONG" }.map { it.simHashHex }.toMutableList()
        for (entry in shortTerm) {
            val isDuplicate = existingLong.any { MemoryEngine.hammingDistance(it, entry.simHashHex) <= 6 }
            if (!isDuplicate) {
                dao.insertMemoryEntry(
                    entry.copy(id = 0, tier = "LONG", source = "HIPPOCAMPUS")
                )
                existingLong.add(entry.simHashHex)
                promoted++
            }
        }
        promoted
    }

    suspend fun upsertSkill(skill: SkillEntity) = dao.upsertSkill(skill)
    suspend fun deleteSkill(id: String) = dao.deleteSkill(id)

    suspend fun upsertBot(bot: BotAgentEntity): Long = dao.upsertBot(bot)
    suspend fun deleteBot(id: Long) = dao.deleteBot(id)

    suspend fun runBotTurn(bot: BotAgentEntity, input: String): CloudCallResult {
        val entry = dao.getVaultEntry(bot.vaultAlias) ?: dao.getVaultEntryByProvider(bot.providerId)
        val provider = CloudProviders.byId(bot.providerId)
        if (entry == null) {
            return CloudCallResult(
                ok = false,
                content = "Bot '${bot.name}' requires vaulted key '${bot.vaultAlias}' (${provider.name}).",
                tokensEstimated = 0,
                latencyMs = 0L
            )
        }
        val res = cloudClient.dispatchWithVaultedKey(
            provider = provider,
            modelId = bot.modelId.ifBlank { provider.defaultModels.first() },
            systemPrompt = bot.systemPrompt,
            userPrompt = input,
            reasoningEffort = "LOW",
            encryptedPayloadBase64 = entry.encryptedPayloadBase64,
            ivBase64 = entry.ivBase64
        )
        TelemetryState.recordGeneration(res.tokensEstimated, res.latencyMs)
        return res
    }

    suspend fun replaceModelBundles(bundles: List<ModelBundleEntity>) {
        dao.clearModelBundles()
        if (bundles.isNotEmpty()) {
            dao.upsertModelBundles(bundles)
        }
    }

    suspend fun setActiveModelBundle(id: String) = dao.setActiveModelBundle(id)
}
