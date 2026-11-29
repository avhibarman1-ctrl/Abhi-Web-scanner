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

@Entity(tableName = "web_sessions")
data class WebSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val browserPackage: String?,
    val browserName: String,
    val accentIndex: Int = 0,
    val lastLaunchedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_media")
data class SavedMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contentUri: String,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawValue: String,
    val category: String,
    val scannedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "direct_chat_logs")
data class DirectChatLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val countryName: String,
    val dialCode: String,
    val phoneNumber: String,
    val messagePreview: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface WebSessionDao {
    @Query("SELECT * FROM web_sessions ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<WebSessionEntity>>

    @Query("SELECT COUNT(*) FROM web_sessions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: WebSessionEntity): Long

    @Query("UPDATE web_sessions SET lastLaunchedAt = :timestamp, browserPackage = :pkg, browserName = :browserName WHERE id = :id")
    suspend fun updateLaunchInfo(id: Long, timestamp: Long, pkg: String?, browserName: String)

    @Query("UPDATE web_sessions SET lastLaunchedAt = NULL")
    suspend fun resetAllLaunchTimestamps()

    @Query("DELETE FROM web_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SavedMediaDao {
    @Query("SELECT * FROM saved_media ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedMediaEntity>>

    @Query("SELECT * FROM saved_media ORDER BY savedAt DESC")
    suspend fun getAll(): List<SavedMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(media: SavedMediaEntity): Long

    @Query("DELETE FROM saved_media WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_media WHERE contentUri = :uri")
    suspend fun deleteByUri(uri: String)
}

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY scannedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<ScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScanHistoryEntity): Long

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clearAll()
}

@Dao
interface DirectChatLogDao {
    @Query("SELECT * FROM direct_chat_logs ORDER BY createdAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<DirectChatLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DirectChatLogEntity): Long

    @Query("DELETE FROM direct_chat_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM direct_chat_logs")
    suspend fun clearAll()
}

@Database(
    entities = [
        WebSessionEntity::class,
        SavedMediaEntity::class,
        ScanHistoryEntity::class,
        DirectChatLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun webSessionDao(): WebSessionDao
    abstract fun savedMediaDao(): SavedMediaDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun directChatLogDao(): DirectChatLogDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "abhi_web_scanner.db",
                ).build().also { instance = it }
            }
        }
    }
}
