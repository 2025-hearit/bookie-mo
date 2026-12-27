package read.book.bookie.shared.di

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings
import com.russhwolf.settings.Settings
import org.koin.core.context.startKoin
import org.koin.dsl.module
import read.book.bookie.shared.data.auth.AppleSignInBridge
import read.book.bookie.shared.data.auth.BridgedAppleSignInProvider
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import read.book.bookie.shared.domain.auth.AppleSignInProvider

/** iOS 앱이 시작될 때 한 번 부른다. */
fun initKoin(appleSignIn: AppleSignInBridge) {
    startKoin { modules(appModules() + iosAuthModule(appleSignIn)) }
}

/** 토큰은 Keychain 에 둔다. */
private fun iosAuthModule(appleSignIn: AppleSignInBridge) =
    module {
        single<TokenStore> { keychainTokenStore(get()) }
        single<AppleSignInProvider> { BridgedAppleSignInProvider(appleSignIn) }
    }

/** Keychain 은 앱을 지워도 남는다. 다시 설치한 앱이 옛 로그인으로 시작하지 않게 첫 실행 때 비운다. */
@OptIn(ExperimentalSettingsImplementation::class)
private fun keychainTokenStore(settings: Settings): TokenStore {
    val store = SettingsTokenStore(KeychainSettings(service = "read.book.bookie.auth"))
    if (!settings.getBoolean(KEY_KEYCHAIN_READY, false)) {
        store.clear()
        store.isRealAccount = false
        // Keychain 을 쓰기 전에 암호화하지 않고 두었던 토큰
        SettingsTokenStore(settings).clear()
        settings.putBoolean(KEY_KEYCHAIN_READY, true)
    }
    return store
}

private const val KEY_KEYCHAIN_READY = "auth.keychainReady"
