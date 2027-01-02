package read.book.bookie.shared.di

import read.book.bookie.shared.data.auth.IosTokenStorage
import read.book.bookie.shared.data.auth.IosTokenStore
import read.book.bookie.shared.data.network.defaultHttpClientFactory
import read.book.bookie.shared.data.network.withApiRequestLogging

fun initIosKoin(
    tokenStorage: IosTokenStorage,
    debugLogging: Boolean,
) = initKoin(
    httpClientFactory = if (debugLogging) defaultHttpClientFactory.withApiRequestLogging(::println) else defaultHttpClientFactory,
    allowDevelopmentSignIn = false,
    tokenStore = IosTokenStore(tokenStorage),
)
