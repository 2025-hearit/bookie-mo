package read.book.bookie.shared.di

import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.SYSTEM
import org.koin.core.parameter.parametersOf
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
        factory { parameters ->
            val accountId = parameters.getOrNull<String>()
            // 장 열람 권한이 계정마다 다르므로 오프라인 캐시도 분리한다.
            val root = accountId?.let { cacheDirectory / "accounts" / it.encodeUtf8().hex() } ?: cacheDirectory
            BookCache(FileSystem.SYSTEM, root)
        }
        factory<BookRepository> { parameters ->
            val accountId = parameters.getOrNull<String>()
            DefaultBookRepository(get(), get { parametersOf(accountId) }, Dispatchers.IO)
        }
        single<ConversationRepository> { ConversationRepositoryImpl(get(), get(), get()) }
        single<AnnotationRepository> { RemoteAnnotationRepository(get(ApiClient)) }
        factory<ReaderPreferences> { parameters -> SettingsReaderPreferences(get(), parameters.getOrNull<String>()) }
    }
