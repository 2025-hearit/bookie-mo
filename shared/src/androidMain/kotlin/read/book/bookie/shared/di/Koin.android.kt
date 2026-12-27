package read.book.bookie.shared.di

import read.book.bookie.shared.data.network.devHttpClient

fun initKoin(debuggable: Boolean) {
    if (debuggable) initKoin(::devHttpClient) else initKoin()
}
