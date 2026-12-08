package com.bookie.app.di

import com.bookie.app.data.book.BookCache
import com.bookie.app.data.book.DefaultBookRepository
import com.bookie.app.data.platform.cacheDirectory
import com.bookie.app.data.reader.SettingsReaderPreferences
import com.bookie.app.domain.book.BookRepository
import com.bookie.app.domain.reader.ReaderPreferences
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import okio.SYSTEM
import org.koin.dsl.module

/** 저장소 구현. 밖에서는 domain 인터페이스로만 받는다. */
internal val dataModule =
    module {
        single<Settings> { Settings() }
        single { BookCache(FileSystem.SYSTEM, cacheDirectory) }
        single<BookRepository> { DefaultBookRepository(get(), get(), Dispatchers.IO) }
        single<ReaderPreferences> { SettingsReaderPreferences(get()) }
    }
