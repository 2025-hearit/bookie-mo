package read.book.bookie.shared.di

import read.book.bookie.shared.data.auth.AuthApi
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.Authenticator
import read.book.bookie.shared.data.auth.DevAuthenticator
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import org.koin.dsl.module

/** 로그인과 토큰. 실제 로그인(#7)은 [Authenticator] 와 [TokenStore] 구현만 바꾼다. */
internal val authModule =
    module {
        single { AuthApi(get(PlainClient)) }
        single<TokenStore> { SettingsTokenStore(get()) }
        single<Authenticator> { DevAuthenticator(get(), get()) }
        single { AuthSession(get(), get(), get()) }
    }
