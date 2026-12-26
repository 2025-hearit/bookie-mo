package read.book.bookie.shared.di

import read.book.bookie.mocknetwork.BookieMockEngine
import read.book.bookie.shared.data.network.engineHttpClientFactory

fun initKoinWithMockNetwork() = initKoin(engineHttpClientFactory(BookieMockEngine()), authenticateConversations = false)
