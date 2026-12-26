package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tiles")
data class TileEntity(
    @PrimaryKey val id: String,
    val title: String,
    val badge: String,
    val route: String,
    val iconName: String,
    val accentHex: String,
    val sortOrder: Int,
    val isCustom: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val content: String,
    val providerLabel: String,
    val reasoningEffort: String,
    val tokenCount: Int,
    val latencyMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey val alias: String,
    val providerId: String,
    val displayLabel: String,
    val encryptedPayloadBase64: String,
    val ivBase64: String,
    val lastFourHint: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val reason: String,
    val sha256: String,
    val tilesJson: String,
    val workspaceManifest: String,
    val activeProvider: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gotchas")
data class GotchaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val signatureHex: String,
    val source: String,
    val summary: String,
    val backtrace: String,
    val activeContext: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "blueprint_tasks")
data class BlueprintTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val title: String,
    val phase: String,
    val status: String,
    val detail: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_entries")
data class MemoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tier: String,
    val title: String,
    val content: String,
    val source: String,
    val simHashHex: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val repo: String,
    val description: String,
    val markdownBody: String,
    val enabled: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bots")
data class BotAgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val systemPrompt: String,
    val skillIdsCsv: String,
    val bindingLabel: String,
    val vaultAlias: String,
    val providerId: String,
    val modelId: String,
    val a11yFlow: String,
    val swarmMode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "model_bundles")
data class ModelBundleEntity(
    @PrimaryKey val id: String,
    val bundleName: String,
    val folderUri: String,
    val fileNamesCsv: String,
    val totalBytes: Long,
    val ggufVersion: Int,
    val tensorCount: Long,
    val hasPleShard: Boolean,
    val hasMmproj: Boolean,
    val hasLora: Boolean,
    val isActive: Boolean = false,
    val scannedAt: Long = System.currentTimeMillis()
)
