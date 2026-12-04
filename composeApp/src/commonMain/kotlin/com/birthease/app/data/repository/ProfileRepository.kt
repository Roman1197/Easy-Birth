package com.birthease.app.data.repository

import com.birthease.app.core.TimeProvider
import com.birthease.app.domain.model.UserProfile
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

/**
 * Local source of truth for the pregnancy profile (due date, goal, favorites, theme).
 * Stored as JSON in platform key-value storage (SharedPreferences / NSUserDefaults), so it is
 * available instantly and offline; [SyncRepository] mirrors it to Firestore.
 */
class ProfileRepository(
    private val settings: Settings,
    private val json: Json,
    private val time: TimeProvider,
) {
    private val _profile = MutableStateFlow(load())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _hasPendingChanges = MutableStateFlow(settings.getBoolean(KEY_PENDING, false))
    val hasPendingChanges: StateFlow<Boolean> = _hasPendingChanges.asStateFlow()

    /** Applies a local edit, stamps it and marks it for upload. */
    fun update(transform: (UserProfile) -> UserProfile) {
        val now = time.nowMillis()
        _profile.update { transform(it).copy(updatedAtEpochMillis = now) }
        persist(pending = true)
    }

    fun acceptDisclaimer() = update { it.copy(disclaimerAcceptedAtEpochMillis = time.nowMillis()) }

    fun toggleFavorite(exerciseId: String) = update { it.toggleFavorite(exerciseId, time.nowMillis()) }

    /** Attaches the local profile to the signed-in Firebase user without discarding local edits. */
    fun bindToUser(uid: String) {
        if (_profile.value.uid == uid) return
        _profile.update { it.copy(uid = uid) }
        persist(pending = true)
    }

    /** Called by sync when the server copy is newer. */
    fun applyRemote(remote: UserProfile) {
        _profile.value = remote
        persist(pending = false)
    }

    fun markSynced(syncedUpdatedAt: Long) {
        if (_profile.value.updatedAtEpochMillis == syncedUpdatedAt) {
            _hasPendingChanges.value = false
            settings.putBoolean(KEY_PENDING, false)
        }
    }

    private fun persist(pending: Boolean) {
        settings.putString(KEY_PROFILE, json.encodeToString(UserProfile.serializer(), _profile.value))
        settings.putBoolean(KEY_PENDING, pending)
        _hasPendingChanges.value = pending
    }

    private fun load(): UserProfile =
        settings.getStringOrNull(KEY_PROFILE)
            ?.let { runCatching { json.decodeFromString(UserProfile.serializer(), it) }.getOrNull() }
            ?: UserProfile(uid = LOCAL_UID)

    companion object {
        const val LOCAL_UID: String = "local"
        private const val KEY_PROFILE = "profile.json"
        private const val KEY_PENDING = "profile.pending_sync"
    }
}
