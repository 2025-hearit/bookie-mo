package read.book.bookie.shared.di

import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import okio.SYSTEM
import org.koin.dsl.module
import read.book.bookie.shared.data.book.BookCache
import read.book.bookie.shared.data.book.DefaultBookRepository
import read.book.bookie.shared.data.cacheDirectory
import read.book.bookie.shared.data.conversation.ConversationRepositoryImpl
import read.book.bookie.shared.data.reader.RemoteAnnotationRepository
import read.book.bookie.shared.data.reader.SettingsReaderPreferences
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.reader.AnnotationRepository
import read.book.bookie.shared.domain.reader.ReaderPreferences

/** 저장소 구현. 밖에서는 domain 인터페이스로만 받는다. */
internal val dataModule =
    module {
        single<Settings> { Settings() }
        single { BookCache(FileSystem.SYSTEM, cacheDirectory) }
        single<BookRepository> { DefaultBookRepository(get(), get(), Dispatchers.IO) }
        single<ConversationRepository> { ConversationRepositoryImpl(get()) }
        single<ReaderPreferences> { SettingsReaderPreferences(get()) }
        single<AnnotationRepository> { RemoteAnnotationRepository(get(ApiClient)) }
    }
