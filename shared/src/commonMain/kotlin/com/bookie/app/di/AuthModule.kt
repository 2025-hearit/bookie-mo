package com.bookie.app.di

import com.bookie.app.data.auth.AuthApi
import com.bookie.app.data.auth.AuthSession
import com.bookie.app.data.auth.Authenticator
import com.bookie.app.data.auth.DevAuthenticator
import com.bookie.app.data.auth.SettingsTokenStore
import com.bookie.app.data.auth.TokenStore
import org.koin.dsl.module

/** 로그인과 토큰. 실제 로그인(#7)은 [Authenticator] 와 [TokenStore] 구현만 바꾼다. */
internal val authModule =
    module {
        single { AuthApi(get(PlainClient)) }
        single<TokenStore> { SettingsTokenStore(get()) }
        single<Authenticator> { DevAuthenticator(get(), get()) }
        single { AuthSession(get(), get(), get()) }
    }
