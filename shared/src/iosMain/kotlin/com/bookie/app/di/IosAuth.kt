package com.bookie.app.di

import com.bookie.app.AppAuth
import com.bookie.app.data.account.AppleSignInBridge
import com.bookie.app.data.account.BridgedAppleSignInProvider
import com.bookie.app.data.account.DefaultAuthRepository
import com.bookie.app.data.account.SettingsTokenStorage
import com.bookie.app.data.account.createAuthRepository
import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings

/**
 * iOS 진입점에서 로그인을 조립한다. 저장소는 앱 전체에서 하나, 토큰은 Keychain 에 둔다.
 *
 * @param appleSignIn Swift 의 `AppleSignInController`
 * @param devLoginEnabled 디버그 빌드에서만 true (Swift `#if DEBUG`)
 */
fun createIosAppAuth(
    appleSignIn: AppleSignInBridge,
    devLoginEnabled: Boolean,
): AppAuth =
    AppAuth(
        repository = IosAuthRepositoryHolder.instance,
        googleIdTokenProvider = null,
        devLoginEnabled = devLoginEnabled,
        appleSignInProvider = BridgedAppleSignInProvider(appleSignIn),
    )

/** DI 가 들어오면(#12 의 Koin) single 로 옮긴다. */
@OptIn(ExperimentalSettingsImplementation::class)
private object IosAuthRepositoryHolder {
    val instance: DefaultAuthRepository by lazy {
        createAuthRepository(SettingsTokenStorage(KeychainSettings(service = KEYCHAIN_SERVICE)))
    }

    private const val KEYCHAIN_SERVICE = "com.bookie.app.auth"
}
