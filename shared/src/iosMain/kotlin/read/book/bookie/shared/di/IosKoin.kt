package read.book.bookie.shared.di

import read.book.bookie.shared.data.auth.IosTokenStorage
import read.book.bookie.shared.data.auth.IosTokenStore
import read.book.bookie.shared.data.network.defaultHttpClientFactory

fun initIosKoin(
    tokenStorage: IosTokenStorage,
) = initKoin(
    httpClientFactory = defaultHttpClientFactory,
    allowDevelopmentSignIn = false,
    tokenStore = IosTokenStore(tokenStorage),
)
