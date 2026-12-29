package read.book.bookie.shared.di

import com.russhwolf.settings.MapSettings
import read.book.bookie.mocknetwork.BookieMockEngine
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.network.engineHttpClientFactory
import read.book.bookie.shared.data.network.withApiRequestLogging

fun initKoinWithMockNetwork() =
    initKoin(
        engineHttpClientFactory(BookieMockEngine()).withApiRequestLogging(::println),
        allowDevelopmentSignIn = false,
        tokenStore = SettingsTokenStore(MapSettings()),
    )
