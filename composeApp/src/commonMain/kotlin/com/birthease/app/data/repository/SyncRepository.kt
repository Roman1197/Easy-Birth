package com.birthease.app.data.repository

import com.birthease.app.core.TimeProvider
import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.local.ContractionDao
import com.birthease.app.data.local.ContractionEntity
import com.birthease.app.data.local.SyncState
import com.birthease.app.domain.model.UserProfile
import com.russhwolf.settings.Settings
import dev.gitlive.firebase.firestore.DocumentReference
import dev.gitlive.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable

/** Firestore shape of a contraction: users/{uid}/contractions/{id}. */
@Serializable
data class ContractionDocument(
    val id: String,
    val sessionId: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val intensity: String? = null,
    val note: String? = null,
    val updatedAt: Long,
    val deleted: Boolean = false,
)

internal fun ContractionEntity.toDocument() = ContractionDocument(
    id = id, sessionId = sessionId, startedAt = startedAt, endedAt = endedAt,
    intensity = intensity, note = note, updatedAt = updatedAt, deleted = deleted,
)

internal fun ContractionDocument.toEntity() = ContractionEntity(
    id = id, sessionId = sessionId, startedAt = startedAt, endedAt = endedAt,
    intensity = intensity, note = note, updatedAt = updatedAt, deleted = deleted,
    syncState = SyncState.SYNCED,
)

/** Last-write-wins merge rules, kept pure so they are unit-testable. */
object SyncMerge {
    /** Apply a remote row unless the local copy is newer or has unsent edits. */
    fun shouldApplyRemote(local: ContractionEntity?, remote: ContractionDocument): Boolean = when {
        local == null -> true
        local.syncState == SyncState.PENDING -> remote.updatedAt > local.updatedAt
        else -> remote.updatedAt > local.updatedAt
    }

    fun shouldApplyRemoteProfile(local: UserProfile, localPending: Boolean, remote: UserProfile): Boolean =
        if (localPending) remote.updatedAtEpochMillis > local.updatedAtEpochMillis
        else remote.updatedAtEpochMillis >= local.updatedAtEpochMillis
}

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val atEpochMillis: Long) : SyncStatus
    /** Offline or a server error. Local data is safe and will be retried. */
    data class Deferred(val reason: String) : SyncStatus
}

/**
 * Mirrors Room + the local profile to Cloud Firestore for the signed-in user.
 *
 * - Push: every PENDING row is written in batches of up to [BATCH_LIMIT].
 * - Pull: rows changed on the server since the last pull (another device) are merged last-write-wins.
 * - Account switch: every local row is re-flagged PENDING so it is uploaded to the new account.
 *
 * Firestore calls are wrapped in [NETWORK_TIMEOUT_MILLIS] timeouts because a write only completes
 * when the server acknowledges it. With no signal the row simply stays PENDING.
 */
class SyncRepository(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository,
    private val contractionDao: ContractionDao,
    private val profileRepository: ProfileRepository,
    private val settings: Settings,
    private val time: TimeProvider,
    private val analytics: AnalyticsTracker,
) {
    private val syncMutex = Mutex()
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    /** Starts automatic sync on sign-in and shortly after any local change. Call once at app start. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            auth.currentUser
                .filterNotNull()
                .map { it.uid }
                .distinctUntilChanged()
                .collect { uid ->
                    onUserChanged(uid)
                    syncNow()
                }
        }
        scope.launch {
            combine(contractionDao.observePendingCount(), profileRepository.hasPendingChanges) { rows, profile ->
                rows > 0 || profile
            }
                .filter { it }
                .debounce(LOCAL_CHANGE_DEBOUNCE_MILLIS)
                .collect { syncNow() }
        }
    }

    /** Safe to call any time (pull-to-refresh, app foreground). Never throws. */
    suspend fun syncNow(): SyncStatus = syncMutex.withLock {
        val uid = auth.currentUser.value?.uid ?: return@withLock SyncStatus.Idle.also { _status.value = it }
        _status.value = SyncStatus.Syncing
        val result = try {
            val completed = withTimeoutOrNull(NETWORK_TIMEOUT_MILLIS) {
                pushContractions(uid)
                pullContractions(uid)
                syncProfile(uid)
                contractionDao.purgeSyncedDeletions()
                true
            }
            if (completed == true) SyncStatus.Synced(time.nowMillis()) else SyncStatus.Deferred("No connection")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            analytics.recordNonFatal(e)
            SyncStatus.Deferred(e.message ?: "Sync failed")
        }
        _status.value = result
        result
    }

    private suspend fun onUserChanged(uid: String) {
        val previous = settings.getStringOrNull(KEY_LAST_UID)
        if (previous != null && previous != uid) {
            contractionDao.markAllPending()
            settings.remove(KEY_LAST_PULL)
        }
        settings.putString(KEY_LAST_UID, uid)
        profileRepository.bindToUser(uid)
    }

    private fun userDoc(uid: String): DocumentReference = firestore.collection(USERS).document(uid)

    private suspend fun pushContractions(uid: String) {
        val pending = contractionDao.getPending()
        if (pending.isEmpty()) return
        val collection = userDoc(uid).collection(CONTRACTIONS)
        pending.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { row ->
                batch.set(collection.document(row.id), ContractionDocument.serializer(), row.toDocument(), merge = true)
            }
            batch.commit()
            chunk.forEach { contractionDao.markSynced(it.id, it.updatedAt) }
        }
    }

    private suspend fun pullContractions(uid: String) {
        val since = settings.getLong(KEY_LAST_PULL, 0L)
        val snapshot = userDoc(uid).collection(CONTRACTIONS)
            .where { "updatedAt" greaterThan since }
            .get()
        val remote = snapshot.documents.map { it.data(ContractionDocument.serializer()) }
        if (remote.isEmpty()) return

        val localById = contractionDao.getByIds(remote.map { it.id }).associateBy { it.id }
        val toApply = remote.filter { SyncMerge.shouldApplyRemote(localById[it.id], it) }.map { it.toEntity() }
        if (toApply.isNotEmpty()) contractionDao.upsertAll(toApply)
        settings.putLong(KEY_LAST_PULL, remote.maxOf { it.updatedAt })
    }

    private suspend fun syncProfile(uid: String) {
        val doc = userDoc(uid)
        val local = profileRepository.profile.value
        val localPending = profileRepository.hasPendingChanges.value
        val snapshot = doc.get()
        val remote = if (snapshot.exists) snapshot.data(UserProfile.serializer()) else null

        if (remote != null && SyncMerge.shouldApplyRemoteProfile(local, localPending, remote)) {
            profileRepository.applyRemote(remote.copy(uid = uid))
        } else if (remote == null || localPending) {
            val toUpload = local.copy(uid = uid)
            doc.set(UserProfile.serializer(), toUpload, merge = true)
            profileRepository.markSynced(toUpload.updatedAtEpochMillis)
        }
    }

    private companion object {
        const val USERS = "users"
        const val CONTRACTIONS = "contractions"
        const val BATCH_LIMIT = 400
        const val NETWORK_TIMEOUT_MILLIS = 20_000L
        const val LOCAL_CHANGE_DEBOUNCE_MILLIS = 3_000L
        const val KEY_LAST_UID = "sync.last_uid"
        const val KEY_LAST_PULL = "sync.last_pull_updated_at"
    }
}
