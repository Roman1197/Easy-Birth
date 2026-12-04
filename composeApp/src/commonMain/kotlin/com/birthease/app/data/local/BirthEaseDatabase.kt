package com.birthease.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Upsert
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.birthease.app.domain.model.ContractionIntensity
import com.birthease.app.domain.model.ContractionRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow

const val DATABASE_FILE_NAME: String = "birthease.db"

/** Local-first sync marker. PENDING rows have changes Firestore has not acknowledged yet. */
object SyncState {
    const val SYNCED: Int = 0
    const val PENDING: Int = 1
}

@Entity(
    tableName = "contractions",
    indices = [Index("sessionId"), Index("startedAt"), Index("syncState")],
)
data class ContractionEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val startedAt: Long,
    val endedAt: Long?,
    val intensity: String?,
    val note: String?,
    val updatedAt: Long,
    /** Soft delete so the deletion can be synced before the row is purged. */
    val deleted: Boolean = false,
    val syncState: Int = SyncState.PENDING,
)

fun ContractionEntity.toDomain(): ContractionRecord = ContractionRecord(
    id = id,
    sessionId = sessionId,
    startedAtEpochMillis = startedAt,
    endedAtEpochMillis = endedAt,
    intensity = intensity?.let { name -> ContractionIntensity.entries.firstOrNull { it.name == name } },
    note = note,
    updatedAtEpochMillis = updatedAt,
)

fun ContractionRecord.toEntity(syncState: Int = SyncState.PENDING, deleted: Boolean = false): ContractionEntity =
    ContractionEntity(
        id = id,
        sessionId = sessionId,
        startedAt = startedAtEpochMillis,
        endedAt = endedAtEpochMillis,
        intensity = intensity?.name,
        note = note,
        updatedAt = updatedAtEpochMillis,
        deleted = deleted,
        syncState = syncState,
    )

@Dao
interface ContractionDao {

    @Query("SELECT * FROM contractions WHERE deleted = 0 ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<ContractionEntity>>

    @Query("SELECT * FROM contractions WHERE deleted = 0 AND startedAt >= :sinceMillis ORDER BY startedAt DESC")
    fun observeSince(sinceMillis: Long): Flow<List<ContractionEntity>>

    @Query("SELECT * FROM contractions WHERE deleted = 0 AND sessionId = :sessionId ORDER BY startedAt ASC")
    fun observeSession(sessionId: String): Flow<List<ContractionEntity>>

    @Query("SELECT sessionId FROM contractions WHERE deleted = 0 ORDER BY startedAt DESC LIMIT 1")
    fun observeLatestSessionId(): Flow<String?>

    @Query("SELECT * FROM contractions WHERE deleted = 0 AND endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<ContractionEntity?>

    @Query("SELECT * FROM contractions WHERE deleted = 0 AND endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActive(): ContractionEntity?

    @Query("SELECT * FROM contractions WHERE deleted = 0 ORDER BY startedAt DESC LIMIT 1")
    suspend fun getLatest(): ContractionEntity?

    @Query("SELECT * FROM contractions WHERE id = :id")
    suspend fun getById(id: String): ContractionEntity?

    @Query("SELECT * FROM contractions WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<ContractionEntity>

    @Upsert
    suspend fun upsert(entity: ContractionEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ContractionEntity>)

    @Query("SELECT * FROM contractions WHERE syncState = 1")
    suspend fun getPending(): List<ContractionEntity>

    @Query("SELECT COUNT(*) FROM contractions WHERE syncState = 1")
    fun observePendingCount(): Flow<Int>

    /** Only clears the flag if the row was not edited again while the upload was in flight. */
    @Query("UPDATE contractions SET syncState = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long)

    /** Used after an account switch so every local row is uploaded to the new account. */
    @Query("UPDATE contractions SET syncState = 1")
    suspend fun markAllPending()

    @Query("UPDATE contractions SET deleted = 1, syncState = 1, updatedAt = :nowMillis WHERE sessionId = :sessionId")
    suspend fun softDeleteSession(sessionId: String, nowMillis: Long)

    @Query("DELETE FROM contractions WHERE deleted = 1 AND syncState = 0")
    suspend fun purgeSyncedDeletions()
}

@Database(entities = [ContractionEntity::class], version = 1, exportSchema = true)
@ConstructedBy(BirthEaseDatabaseConstructor::class)
abstract class BirthEaseDatabase : RoomDatabase() {
    abstract fun contractionDao(): ContractionDao
}

// Room's KSP processor generates the `actual` implementations for every target.
@Suppress("KotlinNoActualForExpect")
expect object BirthEaseDatabaseConstructor : RoomDatabaseConstructor<BirthEaseDatabase> {
    override fun initialize(): BirthEaseDatabase
}

/** Platform builders (androidMain / iosMain) supply the file path; the rest is shared. */
fun buildDatabase(builder: RoomDatabase.Builder<BirthEaseDatabase>): BirthEaseDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
