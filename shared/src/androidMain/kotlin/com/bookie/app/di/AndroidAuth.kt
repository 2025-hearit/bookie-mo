package com.bookie.app.di

import android.app.Activity
import android.content.Context
import com.bookie.app.AppAuth
import com.bookie.app.data.account.CredentialManagerGoogleIdTokenProvider
import com.bookie.app.data.account.DefaultAuthRepository
import com.bookie.app.data.account.EncryptedTokenStorage
import com.bookie.app.data.account.createAuthRepository

/**
 * Android 진입점에서 로그인을 조립한다. 저장소는 앱 전체에서 하나, Google 로그인은 Activity 마다 하나.
 *
 * @param googleServerClientId androidApp 의 `BuildConfig.GOOGLE_SERVER_CLIENT_ID`
 * @param devLoginEnabled 디버그 빌드에서만 true
 */
fun createAndroidAppAuth(
    activity: Activity,
    googleServerClientId: String,
    devLoginEnabled: Boolean,
): AppAuth =
    AppAuth(
        repository = AuthRepositoryHolder.get(activity),
        googleIdTokenProvider = CredentialManagerGoogleIdTokenProvider(activity, googleServerClientId),
        devLoginEnabled = devLoginEnabled,
    )

/** DI 가 들어오면(#12 의 Koin) single 로 옮긴다. */
internal object AuthRepositoryHolder {
    @Volatile
    private var instance: DefaultAuthRepository? = null

    fun get(context: Context): DefaultAuthRepository =
        instance ?: synchronized(this) {
            instance ?: createAuthRepository(EncryptedTokenStorage(context.applicationContext)).also { instance = it }
        }
}
