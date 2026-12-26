package read.book.bookie.shared.di

import io.ktor.client.engine.HttpClientEngineFactory
import read.book.bookie.shared.data.network.devHttpClient
import read.book.bookie.shared.data.network.engineHttpClientFactory

fun initKoin(debuggable: Boolean) {
    if (debuggable) initKoin(::devHttpClient) else initKoin()
}

fun initKoin(
    engineFactory: HttpClientEngineFactory<*>,
    authenticateConversations: Boolean,
) = initKoin(engineHttpClientFactory(engineFactory), authenticateConversations)
