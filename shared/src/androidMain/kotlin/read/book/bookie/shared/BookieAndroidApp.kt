package read.book.bookie.shared

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import read.book.bookie.shared.presentation.auth.GoogleAuthRoute

@Composable
fun BookieAndroidApp(
    activity: Activity,
    googleWebClientId: String,
    useMockGoogleSignIn: Boolean,
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
) {
    val credentialManager = remember(activity) { CredentialManager.create(activity) }
    GoogleAuthRoute(
        requestGoogleIdToken =
            when {
                useMockGoogleSignIn -> {
                    { "mock-google-id-token" }
                }

                googleWebClientId.isBlank() -> {
                    null
                }

                else -> {
                    { credentialManager.requestGoogleIdToken(activity, googleWebClientId) }
                }
            },
        requestAppleCredential = null,
        clearCredentialState = {
            if (!useMockGoogleSignIn) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (_: ClearCredentialException) {
                    // Credential Manager 정리 실패가 이미 종료된 Bookie 세션에 영향을 주지 않는다.
                }
            }
        },
        systemBackHandler = systemBackHandler,
    )
}

private suspend fun CredentialManager.requestGoogleIdToken(
    activity: Activity,
    webClientId: String,
): String? {
    // Google 버튼에서 받은 토큰은 서버가 검증할 Web Client ID를 대상으로 발급된다.
    val request =
        GetCredentialRequest
            .Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
    val credential =
        try {
            getCredential(activity, request).credential
        } catch (_: GetCredentialCancellationException) {
            return null
        }
    check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
    return GoogleIdTokenCredential.createFrom(credential.data).idToken
}
