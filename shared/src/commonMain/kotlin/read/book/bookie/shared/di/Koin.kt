package read.book.bookie.shared.di

import com.russhwolf.settings.Settings
import org.koin.core.context.startKoin
import org.koin.dsl.module
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.defaultHttpClientFactory

internal fun appModules(httpClientFactory: HttpClientFactory = defaultHttpClientFactory) =
    listOf(
        networkModule(httpClientFactory),
        authModule,
        dataModule,
        presentationModule,
    )

/** Android 앱이 시작될 때 한 번 부른다. iOS 는 `initKoin(appleSignIn)` 을 쓴다. */
fun initKoin() = initKoin(defaultHttpClientFactory)

internal fun initKoin(httpClientFactory: HttpClientFactory) {
    startKoin { modules(appModules(httpClientFactory)) }
}

internal fun appModules(
    httpClientFactory: HttpClientFactory,
    tokenSettings: Settings,
) = appModules(httpClientFactory) + module { single<TokenStore> { SettingsTokenStore(tokenSettings) } }

internal fun initKoin(
    httpClientFactory: HttpClientFactory,
    tokenSettings: Settings,
) {
    startKoin { modules(appModules(httpClientFactory, tokenSettings)) }
}
