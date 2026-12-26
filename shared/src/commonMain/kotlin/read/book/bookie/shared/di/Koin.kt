package read.book.bookie.shared.di

import org.koin.core.context.startKoin
import read.book.bookie.shared.data.network.HttpClientFactory
import read.book.bookie.shared.data.network.defaultHttpClientFactory

internal fun appModules(
    httpClientFactory: HttpClientFactory = defaultHttpClientFactory,
    authenticateConversations: Boolean = true,
) = listOf(
    networkModule(httpClientFactory, authenticateConversations),
    authModule,
    dataModule,
    presentationModule,
)

/** 앱이 시작될 때 한 번 부른다. Android 는 BookieApplication, iOS 는 iOSApp. */
fun initKoin() = initKoin(defaultHttpClientFactory)

internal fun initKoin(
    httpClientFactory: HttpClientFactory,
    authenticateConversations: Boolean = true,
) {
    startKoin { modules(appModules(httpClientFactory, authenticateConversations)) }
}
