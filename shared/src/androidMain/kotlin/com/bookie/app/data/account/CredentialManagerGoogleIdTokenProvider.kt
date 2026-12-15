package com.bookie.app.data.account

import android.app.Activity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.bookie.app.domain.auth.GoogleIdTokenProvider
import com.bookie.app.domain.auth.GoogleIdTokenResult
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Credential Manager 의 "Sign in with Google" 버튼 흐름으로 Google ID 토큰을 받는다.
 * 계정 선택 창은 Activity 위에 떠야 하므로 Activity 를 받는다.
 *
 * @param serverClientId **웹** OAuth 클라이언트 id. 백엔드가 ID 토큰의 `aud` 로 확인한다.
 *   이 앱의 패키지·서명 SHA-1 로 만든 Android OAuth 클라이언트가 같은 Google Cloud 프로젝트에 있어야 한다.
 */
internal class CredentialManagerGoogleIdTokenProvider(
    private val activity: Activity,
    private val serverClientId: String,
) : GoogleIdTokenProvider {
    private val credentialManager = CredentialManager.create(activity)

    override suspend fun requestIdToken(): GoogleIdTokenResult {
        if (serverClientId.isBlank()) return GoogleIdTokenResult.NotConfigured
        val request =
            GetCredentialRequest
                .Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId).build())
                .build()
        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GoogleIdTokenResult.Failed(null)
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleIdTokenResult.Canceled
        } catch (_: NoCredentialException) {
            GoogleIdTokenResult.NoAccount
        } catch (e: GetCredentialException) {
            // 콘솔에 이 빌드의 SHA-1 이 없거나 Play 서비스가 없을 때도 여기로 온다.
            GoogleIdTokenResult.Failed(e)
        } catch (e: GoogleIdTokenParsingException) {
            GoogleIdTokenResult.Failed(e)
        }
    }

    override suspend fun clearCredentialState() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // 지우지 못해도 로그아웃은 계속한다. 다음 로그인에서 계정 선택이 자동으로 될 수 있을 뿐이다.
        }
    }
}
