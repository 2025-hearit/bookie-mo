package read.book.bookie.shared.di

import org.koin.dsl.module
import read.book.bookie.shared.data.auth.AuthApi
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.BackendDevelopmentSignIn
import read.book.bookie.shared.data.auth.DevelopmentSignIn
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore

internal fun authModule(
    allowDevelopmentSignIn: Boolean,
    tokenStore: TokenStore?,
) = module {
    single { AuthApi(get(PlainClient)) }
    single<TokenStore> { tokenStore ?: SettingsTokenStore(get()) }
    if (allowDevelopmentSignIn) single<DevelopmentSignIn> { BackendDevelopmentSignIn(get(), get()) }
    single { AuthSession(get(), getOrNull(), get()) }
}
