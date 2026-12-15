package com.birthease.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.AuthenticationServices.ASAuthorization
import platform.AuthenticationServices.ASAuthorizationAppleIDCredential
import platform.AuthenticationServices.ASAuthorizationAppleIDProvider
import platform.AuthenticationServices.ASAuthorizationController
import platform.AuthenticationServices.ASAuthorizationControllerDelegateProtocol
import platform.AuthenticationServices.ASAuthorizationControllerPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASAuthorizationErrorCanceled
import platform.AuthenticationServices.ASAuthorizationScopeEmail
import platform.AuthenticationServices.ASAuthorizationScopeFullName
import platform.AuthenticationServices.ASPresentationAnchor
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSError
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.UIKit.UIApplication
import platform.darwin.NSObject
import kotlin.uuid.Uuid

@Composable
actual fun rememberSignInLauncher(onResult: (SignInResult) -> Unit): SignInLauncher {
    val callback by rememberUpdatedState(onResult)
    return remember { AppleSignInLauncher { callback(it) } }
}

/**
 * Sign in with Apple. Firebase requires a nonce: Apple receives its SHA-256 hash, Firebase gets the raw value.
 * Requires the "Sign in with Apple" capability in Xcode.
 */
private class AppleSignInLauncher(private val onResult: (SignInResult) -> Unit) : SignInLauncher {

    override val providers = listOf(SignInProvider.APPLE)

    // ASAuthorizationController holds its delegate weakly; keep both alive until the flow ends.
    private var controller: ASAuthorizationController? = null
    private var delegate: AppleDelegate? = null

    override fun launch(provider: SignInProvider) {
        val rawNonce = (Uuid.random().toHexString() + Uuid.random().toHexString())
        val request = ASAuthorizationAppleIDProvider().createRequest().apply {
            requestedScopes = listOf(ASAuthorizationScopeEmail, ASAuthorizationScopeFullName)
            nonce = sha256Hex(rawNonce)
        }
        val d = AppleDelegate(rawNonce) { result ->
            onResult(result)
            controller = null
            delegate = null
        }
        val c = ASAuthorizationController(authorizationRequests = listOf(request))
        c.delegate = d
        c.presentationContextProvider = d
        delegate = d
        controller = c
        c.performRequests()
    }
}

private class AppleDelegate(
    private val rawNonce: String,
    private val onResult: (SignInResult) -> Unit,
) : NSObject(),
    ASAuthorizationControllerDelegateProtocol,
    ASAuthorizationControllerPresentationContextProvidingProtocol {

    @ObjCSignatureOverride
    override fun authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization: ASAuthorization) {
        val credential = didCompleteWithAuthorization.credential as? ASAuthorizationAppleIDCredential
        val token = credential?.identityToken
            ?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }
        onResult(
            if (token != null) SignInResult.Apple(idToken = token, rawNonce = rawNonce)
            else SignInResult.Failed("Apple returned no identity token"),
        )
    }

    @ObjCSignatureOverride
    override fun authorizationController(controller: ASAuthorizationController, didCompleteWithError: NSError) {
        onResult(
            if (didCompleteWithError.code == ASAuthorizationErrorCanceled) SignInResult.Cancelled
            else SignInResult.Failed(didCompleteWithError.localizedDescription),
        )
    }

    override fun presentationAnchorForAuthorizationController(controller: ASAuthorizationController): ASPresentationAnchor? =
        UIApplication.sharedApplication.keyWindow
}

@OptIn(ExperimentalForeignApi::class)
private fun sha256Hex(input: String): String {
    val bytes = input.encodeToByteArray()
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    bytes.usePinned { inPinned ->
        digest.usePinned { outPinned ->
            CC_SHA256(inPinned.addressOf(0), bytes.size.convert(), outPinned.addressOf(0))
        }
    }
    return digest.joinToString("") { it.toString(16).padStart(2, '0') }
}
