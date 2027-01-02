package read.book.bookie.shared

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.suspendCancellableCoroutine
import read.book.bookie.shared.data.auth.AppleCredential
import read.book.bookie.shared.presentation.auth.GoogleAuthRoute
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

fun interface IosGoogleSignInCallback {
    fun complete(
        idToken: String?,
        failed: Boolean,
    )
}

interface IosGoogleSignIn {
    val isConfigured: Boolean

    fun requestIdToken(callback: IosGoogleSignInCallback)

    fun clearCredentialState()
}

fun interface IosAppleSignInCallback {
    /** 사용자가 취소하면 [credential]은 null이고 [failed]는 false다. */
    fun complete(
        credential: AppleCredential?,
        failed: Boolean,
    )
}

/** Swift가 구현하는 Sign in with Apple (iosApp `AppleSignInProvider.swift`) */
interface IosAppleSignIn {
    /** @param hashedNonce 원본 nonce의 SHA-256 hex. Apple 요청의 `nonce`에 그대로 넣는다. */
    fun requestCredential(
        hashedNonce: String,
        callback: IosAppleSignInCallback,
    )
}

fun MainViewController(
    googleSignIn: IosGoogleSignIn?,
    appleSignIn: IosAppleSignIn?,
    useMockSignIn: Boolean,
) = ComposeUIViewController {
    GoogleAuthRoute(
        requestGoogleIdToken =
            when {
                useMockSignIn -> {
                    { "mock-google-id-token" }
                }

                googleSignIn?.isConfigured == true -> {
                    { googleSignIn.awaitIdToken() }
                }

                else -> {
                    null
                }
            },
        requestAppleCredential =
            when {
                useMockSignIn -> {
                    { AppleCredential("mock-apple-id-token", authorizationCode = null, fullName = null) }
                }

                appleSignIn != null -> {
                    { hashedNonce -> appleSignIn.awaitCredential(hashedNonce) }
                }

                else -> {
                    null
                }
            },
        clearCredentialState = { googleSignIn?.clearCredentialState() },
        systemBackHandler = { _, _ -> },
    )
}

private suspend fun IosGoogleSignIn.awaitIdToken(): String? =
    suspendCancellableCoroutine { continuation ->
        requestIdToken { idToken, failed ->
            if (failed) {
                continuation.resumeWithException(IllegalStateException("Google Sign-In failed"))
            } else {
                continuation.resume(idToken)
            }
        }
    }

private suspend fun IosAppleSignIn.awaitCredential(hashedNonce: String): AppleCredential? =
    suspendCancellableCoroutine { continuation ->
        requestCredential(hashedNonce) { credential, failed ->
            if (failed) {
                continuation.resumeWithException(IllegalStateException("Sign in with Apple failed"))
            } else {
                continuation.resume(credential)
            }
        }
    }
