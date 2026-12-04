package com.birthease.app.data.repository

import dev.gitlive.firebase.auth.AuthCredential
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.FirebaseAuthUserCollisionException
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.OAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class AuthUser(
    val uid: String,
    val isAnonymous: Boolean,
    val email: String?,
    val displayName: String?,
    val providerIds: List<String>,
)

sealed interface LinkResult {
    /** The anonymous account was upgraded in place; the uid and all data are unchanged. */
    data class Linked(val user: AuthUser) : LinkResult

    /** The credential already belonged to another account, so we signed into that one. Local data is re-uploaded to it. */
    data class SwitchedAccount(val user: AuthUser) : LinkResult

    data class Failed(val message: String) : LinkResult
}

/**
 * Zero-friction auth: every install gets an anonymous Firebase user, so nothing blocks someone
 * in labor. Linking Google or Apple later keeps the same uid and starts syncing across devices.
 *
 * The UI layer obtains provider tokens (Credential Manager on Android, Sign in with Apple on iOS)
 * and passes them here.
 */
interface AuthRepository {
    val currentUser: StateFlow<AuthUser?>
    suspend fun ensureSignedIn(): Result<AuthUser>
    suspend fun linkWithGoogle(idToken: String, accessToken: String?): LinkResult
    suspend fun linkWithApple(idToken: String, rawNonce: String): LinkResult

    /** Signs out of a linked account and immediately continues as a fresh anonymous user. */
    suspend fun signOut(): Result<AuthUser>
}

class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    appScope: CoroutineScope,
) : AuthRepository {

    override val currentUser: StateFlow<AuthUser?> = auth.authStateChanged
        .map { it?.toAuthUser() }
        .stateIn(appScope, SharingStarted.Eagerly, auth.currentUser?.toAuthUser())

    override suspend fun ensureSignedIn(): Result<AuthUser> = runSuspendCatching {
        auth.currentUser?.toAuthUser()
            ?: requireNotNull(auth.signInAnonymously().user) { "Anonymous sign-in returned no user" }.toAuthUser()
    }

    override suspend fun linkWithGoogle(idToken: String, accessToken: String?): LinkResult =
        link(GoogleAuthProvider.credential(idToken = idToken, accessToken = accessToken))

    override suspend fun linkWithApple(idToken: String, rawNonce: String): LinkResult =
        link(OAuthProvider.credential(providerId = APPLE_PROVIDER_ID, idToken = idToken, rawNonce = rawNonce))

    override suspend fun signOut(): Result<AuthUser> = runSuspendCatching {
        auth.signOut()
        requireNotNull(auth.signInAnonymously().user) { "Anonymous sign-in returned no user" }.toAuthUser()
    }

    private suspend fun link(credential: AuthCredential): LinkResult {
        val user = auth.currentUser ?: return LinkResult.Failed("Not signed in yet. Please try again.")
        return try {
            val linked = requireNotNull(user.linkWithCredential(credential).user)
            LinkResult.Linked(linked.toAuthUser())
        } catch (e: CancellationException) {
            throw e
        } catch (collision: FirebaseAuthUserCollisionException) {
            // This Google/Apple account already has BirthEase data: sign into it instead.
            try {
                val existing = requireNotNull(auth.signInWithCredential(credential).user)
                LinkResult.SwitchedAccount(existing.toAuthUser())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LinkResult.Failed(e.message ?: "Could not sign in to the existing account.")
            }
        } catch (e: Exception) {
            LinkResult.Failed(e.message ?: "Could not link your account.")
        }
    }

    private fun FirebaseUser.toAuthUser() = AuthUser(
        uid = uid,
        isAnonymous = isAnonymous,
        email = email,
        displayName = displayName,
        providerIds = providerData.map { it.providerId },
    )

    private companion object {
        const val APPLE_PROVIDER_ID = "apple.com"
    }
}

/** runCatching that never swallows coroutine cancellation. */
internal suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
