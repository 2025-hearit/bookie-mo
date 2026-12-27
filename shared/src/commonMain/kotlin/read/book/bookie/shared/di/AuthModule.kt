package read.book.bookie.shared.di

import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.clearAuthTokens
import org.koin.dsl.module
import read.book.bookie.shared.data.auth.AuthApi
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.Authenticator
import read.book.bookie.shared.data.auth.DefaultAuthRepository
import read.book.bookie.shared.data.auth.DevAuthenticator
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import read.book.bookie.shared.domain.auth.AppleSignInProvider
import read.book.bookie.shared.domain.auth.AuthRepository

/** 로그인과 토큰. iOS 는 [TokenStore] 를 Keychain 으로 바꾸고 [AppleSignInProvider] 를 더한다. */
internal val authModule =
    module {
        single { AuthApi(get(PlainClient)) }
        single<TokenStore> { SettingsTokenStore(get()) }
        single<Authenticator> { DevAuthenticator(get(), get()) }
        single { AuthSession(get(), get(), get()) }
        single<AuthRepository> {
            val apiClient = get<HttpClient>(ApiClient)
            DefaultAuthRepository(get(), get(), getOrNull<AppleSignInProvider>()) { apiClient.clearAuthTokens() }
        }
    }
