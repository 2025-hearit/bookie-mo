package read.book.bookie.shared.di

import com.russhwolf.settings.Settings
import io.ktor.client.engine.HttpClientEngineFactory
import read.book.bookie.shared.data.network.debugHttpClient
import read.book.bookie.shared.data.network.engineHttpClientFactory

fun initKoin(debuggable: Boolean) {
    if (debuggable) initKoin(::debugHttpClient) else initKoin()
}

fun initKoin(
    engineFactory: HttpClientEngineFactory<*>,
    tokenSettings: Settings,
) = initKoin(engineHttpClientFactory(engineFactory), tokenSettings)
