package com.birthease.app.platform

import androidx.compose.runtime.Composable

enum class SignInProvider { GOOGLE, APPLE }

/** Provider tokens handed to Firebase to link the anonymous account. */
sealed interface SignInResult {
    data class Google(val idToken: String) : SignInResult
    data class Apple(val idToken: String, val rawNonce: String) : SignInResult
    data object Cancelled : SignInResult
    /** Not configured in this build (e.g. no OAuth client in google-services.json). */
    data object Unavailable : SignInResult
    data class Failed(val detail: String) : SignInResult
}

interface SignInLauncher {
    /** Providers offered on this platform: Google on Android, Apple on iOS. */
    val providers: List<SignInProvider>
    fun launch(provider: SignInProvider)
}

/** Platform sign-in UI (Credential Manager on Android, AuthenticationServices on iOS). */
@Composable
expect fun rememberSignInLauncher(onResult: (SignInResult) -> Unit): SignInLauncher
