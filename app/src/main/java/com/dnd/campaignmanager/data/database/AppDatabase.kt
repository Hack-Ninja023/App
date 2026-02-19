package com.dnd.campaignmanager.data.database

import android.content.Context
import androidx.room.*
import com.dnd.campaignmanager.data.models.GeneratedContent
import com.dnd.campaignmanager.data.models.PinnedItem
import kotlinx.coroutines.flow.Flow

// ─── DAOs ─────────────────────────────────────────────────────────

@Dao
interface GeneratedContentDao {
    @Query("SELECT * FROM generated_content ORDER BY createdAt DESC")
    fun getAll(): Flow<List<GeneratedContent>>

    @Query("SELECT * FROM generated_content WHERE type = :type ORDER BY createdAt DESC")
    fun getByType(type: String): Flow<List<GeneratedContent>>

    @Query("SELECT * FROM generated_content WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun search(query: String): Flow<List<GeneratedContent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(content: GeneratedContent)

    @Delete
    suspend fun delete(content: GeneratedContent)

    @Query("DELETE FROM generated_content WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PinnedItemDao {
    @Query("SELECT * FROM pinned_items ORDER BY pinnedAt DESC")
    fun getAll(): Flow<List<PinnedItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PinnedItem)

    @Delete
    suspend fun delete(item: PinnedItem)

    @Query("DELETE FROM pinned_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM pinned_items WHERE path = :path")
    suspend fun isPinned(path: String): Int
}

// ─── Database ─────────────────────────────────────────────────────

@Database(
    entities = [GeneratedContent::class, PinnedItem::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun generatedContentDao(): GeneratedContentDao
    abstract fun pinnedItemDao(): PinnedItemDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dnd_campaign_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
