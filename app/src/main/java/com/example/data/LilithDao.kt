package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LilithDao {
    @Query("SELECT * FROM tiles ORDER BY sortOrder ASC")
    fun observeTiles(): Flow<List<TileEntity>>

    @Query("SELECT * FROM tiles ORDER BY sortOrder ASC")
    suspend fun getTilesSnapshot(): List<TileEntity>

    @Query("SELECT COUNT(*) FROM tiles")
    suspend fun countTiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTiles(tiles: List<TileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTile(tile: TileEntity)

    @Query("DELETE FROM tiles WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomTile(id: String)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(msg: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM vault_entries ORDER BY alias ASC")
    fun observeVaultEntries(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries WHERE alias = :alias LIMIT 1")
    suspend fun getVaultEntry(alias: String): VaultEntryEntity?

    @Query("SELECT * FROM vault_entries WHERE providerId = :providerId LIMIT 1")
    suspend fun getVaultEntryByProvider(providerId: String): VaultEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVaultEntry(entry: VaultEntryEntity)

    @Query("DELETE FROM vault_entries WHERE alias = :alias")
    suspend fun deleteVaultEntry(alias: String)

    @Query("SELECT * FROM snapshots ORDER BY createdAt DESC LIMIT 16")
    fun observeSnapshots(): Flow<List<SnapshotEntity>>

    @Query("SELECT * FROM snapshots WHERE id = :id LIMIT 1")
    suspend fun getSnapshot(id: Long): SnapshotEntity?

    @Insert
    suspend fun insertSnapshot(snapshot: SnapshotEntity): Long

    @Query("DELETE FROM snapshots WHERE id NOT IN (SELECT id FROM snapshots ORDER BY createdAt DESC LIMIT 16)")
    suspend fun pruneSnapshots()

    @Query("SELECT * FROM gotchas ORDER BY timestamp DESC")
    fun observeGotchas(): Flow<List<GotchaEntity>>

    @Insert
    suspend fun insertGotcha(gotcha: GotchaEntity)

    @Query("DELETE FROM gotchas")
    suspend fun clearGotchas()

    @Query("SELECT * FROM blueprint_tasks ORDER BY code ASC")
    fun observeBlueprintTasks(): Flow<List<BlueprintTaskEntity>>

    @Query("SELECT COUNT(*) FROM blueprint_tasks")
    suspend fun countBlueprintTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlueprintTasks(tasks: List<BlueprintTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlueprintTask(task: BlueprintTaskEntity)

    @Query("DELETE FROM blueprint_tasks WHERE id = :id")
    suspend fun deleteBlueprintTask(id: Long)

    @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
    fun observeMemoryEntries(): Flow<List<MemoryEntryEntity>>

    @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
    suspend fun getMemoryEntriesSnapshot(): List<MemoryEntryEntity>

    @Insert
    suspend fun insertMemoryEntry(entry: MemoryEntryEntity)

    @Query("DELETE FROM memory_entries WHERE id = :id")
    suspend fun deleteMemoryEntry(id: Long)

    @Query("SELECT * FROM skills ORDER BY name ASC")
    fun observeSkills(): Flow<List<SkillEntity>>

    @Query("SELECT COUNT(*) FROM skills")
    suspend fun countSkills(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkills(skills: List<SkillEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(skill: SkillEntity)

    @Query("DELETE FROM skills WHERE id = :id")
    suspend fun deleteSkill(id: String)

    @Query("SELECT * FROM bots ORDER BY updatedAt DESC")
    fun observeBots(): Flow<List<BotAgentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBot(bot: BotAgentEntity): Long

    @Query("DELETE FROM bots WHERE id = :id")
    suspend fun deleteBot(id: Long)

    @Query("SELECT * FROM model_bundles ORDER BY isActive DESC, bundleName ASC")
    fun observeModelBundles(): Flow<List<ModelBundleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModelBundles(bundles: List<ModelBundleEntity>)

    @Query("UPDATE model_bundles SET isActive = (id = :activeId)")
    suspend fun setActiveModelBundle(activeId: String)

    @Query("DELETE FROM model_bundles")
    suspend fun clearModelBundles()
}
