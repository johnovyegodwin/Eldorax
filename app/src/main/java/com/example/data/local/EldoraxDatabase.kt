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

@Entity(tableName = "cached_signs")
data class CachedSignEntity(
    @PrimaryKey val cacheKey: String, // "${token.uppercase()}|$personaId|$dialect"
    val token: String,
    val kind: String,
    val hint: String?,
    val dialect: String,
    val personaId: String,
    val imageUrl: String,
    val localFilePath: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_words")
data class CachedWordEntity(
    @PrimaryKey val wordKey: String, // "${token.uppercase()}|$personaId|$dialect"
    val token: String,
    val kind: String,
    val hint: String?,
    val dialect: String,
    val personaId: String,
    val imageUrl: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_activities")
data class LocalActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityType: String, // "practice" | "quiz"
    val label: String,
    val scorePercent: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_phrases")
data class SavedPhraseEntity(
    @PrimaryKey val id: String,
    val text: String,
    val scenario: String,
    val dialect: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface CachedSignDao {
    @Query("SELECT * FROM cached_signs WHERE cacheKey = :key LIMIT 1")
    suspend fun getByKey(key: String): CachedSignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedSignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CachedSignEntity>)

    @Query("SELECT * FROM cached_signs")
    suspend fun getAll(): List<CachedSignEntity>

    @Query("DELETE FROM cached_signs")
    suspend fun clearAll()
}

@Dao
interface CachedWordDao {
    @Query(
        "SELECT * FROM cached_words WHERE dialect = :dialect AND personaId = :personaId " +
            "AND (:query = '' OR token LIKE '%' || :query || '%' OR IFNULL(hint, '') LIKE '%' || :query || '%') " +
            "ORDER BY token ASC"
    )
    suspend fun searchWords(dialect: String, personaId: String, query: String): List<CachedWordEntity>

    @Query("SELECT * FROM cached_words ORDER BY updatedAt DESC")
    suspend fun getAllWords(): List<CachedWordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(words: List<CachedWordEntity>)

    @Query("DELETE FROM cached_words")
    suspend fun clearAll()
}

@Dao
interface LocalActivityDao {
    @Query("SELECT COUNT(*) FROM local_activities")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM local_activities ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<LocalActivityEntity>>

    @Insert
    suspend fun insert(activity: LocalActivityEntity)

    @Query("DELETE FROM local_activities")
    suspend fun clearAll()
}

@Dao
interface SavedPhraseDao {
    @Query("SELECT * FROM saved_phrases ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<SavedPhraseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(phrase: SavedPhraseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(phrases: List<SavedPhraseEntity>)

    @Query("DELETE FROM saved_phrases WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM saved_phrases")
    suspend fun clearAll()
}

@Database(
    entities = [
        CachedSignEntity::class,
        CachedWordEntity::class,
        LocalActivityEntity::class,
        SavedPhraseEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class EldoraxDatabase : RoomDatabase() {
    abstract fun cachedSignDao(): CachedSignDao
    abstract fun cachedWordDao(): CachedWordDao
    abstract fun localActivityDao(): LocalActivityDao
    abstract fun savedPhraseDao(): SavedPhraseDao

    companion object {
        @Volatile
        private var INSTANCE: EldoraxDatabase? = null

        fun getInstance(context: Context): EldoraxDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EldoraxDatabase::class.java,
                    "eldorax_plus.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
