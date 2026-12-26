package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TileEntity::class,
        ChatMessageEntity::class,
        VaultEntryEntity::class,
        SnapshotEntity::class,
        GotchaEntity::class,
        BlueprintTaskEntity::class,
        MemoryEntryEntity::class,
        SkillEntity::class,
        BotAgentEntity::class,
        ModelBundleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LilithDatabase : RoomDatabase() {
    abstract fun lilithDao(): LilithDao

    companion object {
        @Volatile
        private var INSTANCE: LilithDatabase? = null

        fun getInstance(context: Context): LilithDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LilithDatabase::class.java,
                    "lilith_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
