package read.book.bookie.shared.di

import org.koin.core.context.startKoin
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.defaultHttpClientFactory

internal fun appModules(
    httpClientFactory: HttpClientFactory = defaultHttpClientFactory,
    mockNetwork: Boolean = false,
) = listOf(
    networkModule(httpClientFactory, mockNetwork),
    authModule,
    dataModule,
    presentationModule,
)

/** 앱이 시작될 때 한 번 부른다. Android 는 BookieApplication, iOS 는 iOSApp. */
fun initKoin() = initKoin(defaultHttpClientFactory)

fun initKoinWithMockNetwork() = initKoin(mockNetwork = true)

internal fun initKoin(
    httpClientFactory: HttpClientFactory = defaultHttpClientFactory,
    mockNetwork: Boolean = false,
) {
    startKoin { modules(appModules(httpClientFactory, mockNetwork)) }
}
