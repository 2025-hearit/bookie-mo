package com.bookie.app.di

import com.bookie.app.data.auth.AuthApi
import com.bookie.app.data.auth.AuthSession
import com.bookie.app.data.book.BookApi
import com.bookie.app.data.book.BookCache
import com.bookie.app.data.book.RemoteBookRepository
import com.bookie.app.data.network.apiHttpClient
import com.bookie.app.data.network.plainHttpClient
import com.bookie.app.data.platform.cacheDirectory
import com.bookie.app.data.reader.ReaderPreferences
import com.bookie.app.domain.book.BookRepository
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import okio.SYSTEM

/** 앱 전체에서 하나씩 쓰는 객체를 만든다. */
internal object AppContainer {
    private val settings by lazy { Settings() }
    private val plainClient by lazy { plainHttpClient() }
    private val apiClient by lazy { apiHttpClient(AuthSession(AuthApi(plainClient), settings)) }

    val readerPreferences by lazy { ReaderPreferences(settings) }
    val bookRepository: BookRepository by lazy {
        RemoteBookRepository(
            api = BookApi(apiClient, plainClient),
            cache = BookCache(FileSystem.SYSTEM, cacheDirectory),
            dispatcher = Dispatchers.IO,
        )
    }
}
