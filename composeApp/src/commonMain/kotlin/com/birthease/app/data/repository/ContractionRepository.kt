package com.birthease.app.data.repository

import com.birthease.app.core.IdGenerator
import com.birthease.app.core.TimeProvider
import com.birthease.app.data.local.ContractionDao
import com.birthease.app.data.local.SyncState
import com.birthease.app.data.local.toDomain
import com.birthease.app.data.local.toEntity
import com.birthease.app.domain.model.ContractionIntensity
import com.birthease.app.domain.model.ContractionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Offline-first contraction log. Every write lands in Room first (works with no signal in a
 * delivery room) and is flagged PENDING; [SyncRepository] uploads it when a connection exists.
 *
 * The timer itself is never gated. Premium only widens how far back [observeHistory] can look.
 */
interface ContractionRepository {
    val activeContraction: Flow<ContractionRecord?>

    /** Contractions in the latest labor session, oldest first (what the timer screen shows). */
    val currentSession: Flow<List<ContractionRecord>>

    /** Newest first. Pass null for full history (premium) or a cut-off for the free window. */
    fun observeHistory(sinceEpochMillis: Long?): Flow<List<ContractionRecord>>

    suspend fun startContraction(): ContractionRecord
    suspend fun stopContraction(): ContractionRecord?

    /** The single big button: starts if idle, stops if a contraction is running. */
    suspend fun toggle(): ContractionRecord

    suspend fun updateDetails(id: String, intensity: ContractionIntensity?, note: String?)
    suspend fun delete(id: String)
    suspend fun deleteSession(sessionId: String)
}

class ContractionRepositoryImpl(
    private val dao: ContractionDao,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) : ContractionRepository {

    /** Serializes start/stop so a double-tap can never create two running contractions. */
    private val writeLock = Mutex()

    override val activeContraction: Flow<ContractionRecord?> =
        dao.observeActive().map { it?.toDomain() }

    override val currentSession: Flow<List<ContractionRecord>> =
        dao.observeLatestSessionId().flatMapLatest { sessionId ->
            if (sessionId == null) {
                flowOf(emptyList())
            } else {
                dao.observeSession(sessionId).map { rows -> rows.map { it.toDomain() } }
            }
        }

    override fun observeHistory(sinceEpochMillis: Long?): Flow<List<ContractionRecord>> {
        val source = if (sinceEpochMillis == null) dao.observeAll() else dao.observeSince(sinceEpochMillis)
        return source.map { rows -> rows.map { it.toDomain() } }
    }

    override suspend fun startContraction(): ContractionRecord = writeLock.withLock { startLocked() }

    override suspend fun stopContraction(): ContractionRecord? = writeLock.withLock { stopLocked() }

    override suspend fun toggle(): ContractionRecord = writeLock.withLock {
        stopLocked() ?: startLocked()
    }

    override suspend fun updateDetails(id: String, intensity: ContractionIntensity?, note: String?) {
        writeLock.withLock {
            val existing = dao.getById(id)?.takeUnless { it.deleted } ?: return
            dao.upsert(
                existing.copy(
                    intensity = intensity?.name,
                    note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_NOTE_LENGTH),
                    updatedAt = time.nowMillis(),
                    syncState = SyncState.PENDING,
                ),
            )
        }
    }

    override suspend fun delete(id: String) {
        writeLock.withLock {
            val existing = dao.getById(id) ?: return
            dao.upsert(existing.copy(deleted = true, updatedAt = time.nowMillis(), syncState = SyncState.PENDING))
        }
    }

    override suspend fun deleteSession(sessionId: String) {
        writeLock.withLock { dao.softDeleteSession(sessionId, time.nowMillis()) }
    }

    private suspend fun startLocked(): ContractionRecord {
        dao.getActive()?.let { return it.toDomain() }
        val now = time.nowMillis()
        val latest = dao.getLatest()
        val continuesSession = latest != null && now - (latest.endedAt ?: latest.startedAt) < SESSION_GAP_MILLIS
        val record = ContractionRecord(
            id = ids.newId(),
            sessionId = if (continuesSession) latest!!.sessionId else ids.newId(),
            startedAtEpochMillis = now,
            updatedAtEpochMillis = now,
        )
        dao.upsert(record.toEntity())
        return record
    }

    private suspend fun stopLocked(): ContractionRecord? {
        val active = dao.getActive() ?: return null
        val now = time.nowMillis()
        // Guard against a forgotten running timer (e.g. phone died mid-contraction).
        val end = now.coerceAtMost(active.startedAt + MAX_CONTRACTION_MILLIS)
        val stopped = active.toDomain().end(end).copy(updatedAtEpochMillis = now)
        dao.upsert(stopped.toEntity())
        return stopped
    }

    companion object {
        /** A gap longer than this starts a new labor session (e.g. prodromal labor that stopped). */
        const val SESSION_GAP_MILLIS: Long = 6 * 60 * 60 * 1000L

        /** Contractions longer than this are almost certainly a forgotten "Stop" tap. */
        const val MAX_CONTRACTION_MILLIS: Long = 5 * 60 * 1000L

        /** Free tier shows the last 24 hours; premium unlocks full history. */
        const val FREE_HISTORY_WINDOW_MILLIS: Long = 24 * 60 * 60 * 1000L

        private const val MAX_NOTE_LENGTH = 500
    }
}
