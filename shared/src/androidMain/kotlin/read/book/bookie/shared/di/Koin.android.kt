package read.book.bookie.shared.di

import android.content.Context
import com.russhwolf.settings.Settings
import io.ktor.client.engine.HttpClientEngineFactory
import read.book.bookie.shared.data.auth.AndroidKeystoreTokenStore
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.network.debugHttpClient
import read.book.bookie.shared.data.network.defaultHttpClientFactory
import read.book.bookie.shared.data.network.engineHttpClientFactory

fun initKoin(
    context: Context,
    debuggable: Boolean,
) = initKoin(
    httpClientFactory = if (debuggable) ::debugHttpClient else defaultHttpClientFactory,
    allowDevelopmentSignIn = false,
    tokenStore = AndroidKeystoreTokenStore(context),
)

fun initKoin(
    engineFactory: HttpClientEngineFactory<*>,
    tokenSettings: Settings,
) = initKoin(
    httpClientFactory = engineHttpClientFactory(engineFactory),
    allowDevelopmentSignIn = false,
    tokenStore = SettingsTokenStore(tokenSettings),
)
