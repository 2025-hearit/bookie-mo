package read.book.bookie.shared.di

import com.russhwolf.settings.MapSettings
import read.book.bookie.mocknetwork.BookieMockEngine
import read.book.bookie.shared.data.network.engineHttpClientFactory

fun initKoinWithMockNetwork() = initKoin(engineHttpClientFactory(BookieMockEngine()), tokenSettings = MapSettings())
