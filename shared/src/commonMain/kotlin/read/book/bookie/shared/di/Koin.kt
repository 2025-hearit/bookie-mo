package read.book.bookie.shared.di

import org.koin.core.context.startKoin

internal val appModules = listOf(networkModule, authModule, dataModule, presentationModule)

/** 앱이 시작될 때 한 번 부른다. Android 는 BookieApplication, iOS 는 iOSApp. */
fun initKoin() {
    startKoin { modules(appModules) }
}
