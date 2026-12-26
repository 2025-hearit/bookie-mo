package read.book.bookie.shared.di

import org.koin.core.context.startKoin
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.defaultHttpClientFactory
import read.book.bookie.shared.data.network.mockHttpClientFactory

internal fun appModules(httpClientFactory: HttpClientFactory = defaultHttpClientFactory) =
    listOf(networkModule(httpClientFactory), authModule, dataModule, presentationModule)

/** 앱이 시작될 때 한 번 부른다. Android 는 BookieApplication, iOS 는 iOSApp. */
fun initKoin() = initKoin(defaultHttpClientFactory)

fun initKoinWithMockNetwork() = initKoin(mockHttpClientFactory)

internal fun initKoin(httpClientFactory: HttpClientFactory) {
    startKoin { modules(appModules(httpClientFactory)) }
}
