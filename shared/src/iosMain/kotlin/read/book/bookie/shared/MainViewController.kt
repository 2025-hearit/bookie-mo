package read.book.bookie.shared

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.suspendCancellableCoroutine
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

fun MainViewController(
    googleSignIn: IosGoogleSignIn?,
    useMockGoogleSignIn: Boolean,
) = ComposeUIViewController {
    GoogleAuthRoute(
        requestGoogleIdToken =
            when {
                useMockGoogleSignIn -> {
                    { "mock-google-id-token" }
                }

                googleSignIn?.isConfigured == true -> {
                    { googleSignIn.awaitIdToken() }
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
