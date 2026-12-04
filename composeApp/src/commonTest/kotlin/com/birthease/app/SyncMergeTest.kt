package com.birthease.app

import com.birthease.app.data.local.ContractionEntity
import com.birthease.app.data.local.SyncState
import com.birthease.app.data.repository.ContractionDocument
import com.birthease.app.data.repository.SyncMerge
import com.birthease.app.domain.model.UserProfile
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncMergeTest {

    private fun local(updatedAt: Long, state: Int) = ContractionEntity(
        id = "c1", sessionId = "s", startedAt = 0, endedAt = 60_000, intensity = null, note = null,
        updatedAt = updatedAt, syncState = state,
    )

    private fun remote(updatedAt: Long) = ContractionDocument(
        id = "c1", sessionId = "s", startedAt = 0, endedAt = 60_000, updatedAt = updatedAt,
    )

    @Test
    fun unknownRowIsApplied() = assertTrue(SyncMerge.shouldApplyRemote(null, remote(10)))

    @Test
    fun newerRemoteWins() = assertTrue(SyncMerge.shouldApplyRemote(local(5, SyncState.SYNCED), remote(10)))

    @Test
    fun pendingLocalEditIsKeptWhenNewer() =
        assertFalse(SyncMerge.shouldApplyRemote(local(20, SyncState.PENDING), remote(10)))

    @Test
    fun pendingProfileIsNotOverwrittenByOlderServerCopy() {
        val local = UserProfile(uid = "u", updatedAtEpochMillis = 20)
        val remote = UserProfile(uid = "u", updatedAtEpochMillis = 10)
        assertFalse(SyncMerge.shouldApplyRemoteProfile(local, localPending = true, remote = remote))
    }
}
