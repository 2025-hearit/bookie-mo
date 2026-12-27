package read.book.bookie.shared.di

import org.koin.core.context.startKoin
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.defaultHttpClientFactory

internal fun appModules(httpClientFactory: HttpClientFactory = defaultHttpClientFactory) =
    listOf(networkModule(httpClientFactory), authModule, dataModule, presentationModule)

/** Android 앱이 시작될 때 한 번 부른다. iOS 는 `initKoin(appleSignIn)` 을 쓴다. */
fun initKoin() = initKoin(defaultHttpClientFactory)

internal fun initKoin(httpClientFactory: HttpClientFactory) {
    startKoin { modules(appModules(httpClientFactory)) }
}
