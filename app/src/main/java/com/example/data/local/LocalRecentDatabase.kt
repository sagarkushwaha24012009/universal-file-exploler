package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val departmentId: String,
    val sizeBytes: Long,
    val sha256Hex: String,
    val lastOpenedAt: Long
)

@Entity(tableName = "saved_folder_roots")
data class SavedFolderRootEntity(
    @PrimaryKey val treeUriString: String,
    val displayLabel: String,
    val addedAt: Long,
    val lastOpenedAt: Long
)

@Entity(tableName = "playback_resume")
data class PlaybackResumeEntity(
    @PrimaryKey val uriString: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

@Dao
interface RecentFileDao {
    @Query("SELECT * FROM recent_files ORDER BY lastOpenedAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<RecentFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentFileEntity)

    @Query("DELETE FROM recent_files WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)

    @Query("DELETE FROM recent_files")
    suspend fun clearAll()
}

@Dao
interface SavedFolderRootDao {
    @Query("SELECT * FROM saved_folder_roots ORDER BY lastOpenedAt DESC")
    fun observeRoots(): Flow<List<SavedFolderRootEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(root: SavedFolderRootEntity)

    @Query("UPDATE saved_folder_roots SET lastOpenedAt = :timestamp WHERE treeUriString = :treeUri")
    suspend fun touch(treeUri: String, timestamp: Long)

    @Query("DELETE FROM saved_folder_roots WHERE treeUriString = :treeUri")
    suspend fun delete(treeUri: String)
}

@Dao
interface PlaybackResumeDao {
    @Query("SELECT * FROM playback_resume WHERE uriString = :uriString LIMIT 1")
    suspend fun getByUri(uriString: String): PlaybackResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PlaybackResumeEntity)

    @Query("DELETE FROM playback_resume WHERE uriString = :uriString")
    suspend fun delete(uriString: String)
}

@Database(
    entities = [RecentFileEntity::class, SavedFolderRootEntity::class, PlaybackResumeEntity::class],
    version = 3,
    exportSchema = false
)
abstract class LocalRecentDatabase : RoomDatabase() {
    abstract fun recentFileDao(): RecentFileDao
    abstract fun savedFolderRootDao(): SavedFolderRootDao
    abstract fun playbackResumeDao(): PlaybackResumeDao

    companion object {
        @Volatile
        private var INSTANCE: LocalRecentDatabase? = null

        fun getInstance(context: Context): LocalRecentDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalRecentDatabase::class.java,
                    "file_studio_local_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
    }
}
