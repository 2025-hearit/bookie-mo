package read.book.bookie.shared.di

import com.russhwolf.settings.Settings
import org.koin.core.context.startKoin
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.defaultHttpClientFactory

internal fun appModules(
    httpClientFactory: HttpClientFactory = defaultHttpClientFactory,
    allowDevelopmentSignIn: Boolean = true,
    tokenStore: TokenStore? = null,
) = listOf(
    networkModule(httpClientFactory),
    authModule(allowDevelopmentSignIn, tokenStore),
    dataModule,
    presentationModule,
)

/** 앱이 시작될 때 한 번 부른다. Android 는 BookieApplication, iOS 는 iOSApp. */
fun initKoin() = initKoin(defaultHttpClientFactory)

internal fun initKoin(
    httpClientFactory: HttpClientFactory,
    allowDevelopmentSignIn: Boolean = true,
    tokenStore: TokenStore? = null,
) {
    startKoin { modules(appModules(httpClientFactory, allowDevelopmentSignIn, tokenStore)) }
}

internal fun appModules(
    httpClientFactory: HttpClientFactory,
    tokenSettings: Settings,
) = appModules(httpClientFactory, tokenStore = SettingsTokenStore(tokenSettings))

internal fun initKoin(
    httpClientFactory: HttpClientFactory,
    tokenSettings: Settings,
) {
    startKoin { modules(appModules(httpClientFactory, tokenSettings)) }
}
