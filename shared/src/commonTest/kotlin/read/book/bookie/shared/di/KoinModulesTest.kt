package read.book.bookie.shared.di

import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import read.book.bookie.mocknetwork.BookieMockEngine
import read.book.bookie.shared.data.auth.Authenticator
import read.book.bookie.shared.data.auth.DevAuthenticator
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import read.book.bookie.shared.data.network.engineHttpClientFactory
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.presentation.conversation.ConversationDetailViewModel
import read.book.bookie.shared.presentation.conversation.ConversationViewModel
import read.book.bookie.shared.presentation.reader.ReaderViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
class KoinModulesTest {
    // 돌리지 않는 디스패처라서 ViewModel 을 만들어도 서버를 부르지 않는다.
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `모든 의존성을 만들 수 있다`() {
        val app = koinApplication { modules(appModules() + module { single<Settings> { MapSettings() } }) }
        val koin = app.koin
        assertIs<ReaderViewModel>(koin.get<ReaderViewModel> { parametersOf("demian") })
        assertIs<ConversationViewModel>(koin.get<ConversationViewModel>())
        assertIs<ConversationDetailViewModel>(koin.get<ConversationDetailViewModel> { parametersOf("conversation-1") })
        assertSame(koin.get<ConversationRepository>(), koin.get<ConversationRepository>())
        assertSame(koin.get<BookRepository>(), koin.get<BookRepository>())
        assertSame(koin.get<ReaderPreferences>(), koin.get<ReaderPreferences>())
        assertIs<SettingsTokenStore>(koin.get<TokenStore>())
        assertIs<DevAuthenticator>(koin.get<Authenticator>())
        app.close()
    }

    @Test
    fun `Mock 대화 목록은 토큰 없이 조회하고 책으로 필터링할 수 있다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine = BookieMockEngine { logs.add(it) }
            val mockModules = appModules(engineHttpClientFactory(engine), authenticateConversations = false)
            val app =
                koinApplication {
                    modules(mockModules + module { single<Settings> { MapSettings() } })
                }
            try {
                val repository = app.koin.get<ConversationRepository>()
                assertEquals(listOf("demian", "pride-and-prejudice"), repository.fetchConversations().map { it.bookId })
                assertEquals("크로머", repository.fetchConversations(book = "demian").single().name)
                assertEquals(emptyList(), repository.fetchConversations(book = "unknown"))
                val latest = repository.fetchMessages("mock-conversation-1", limit = 1)
                assertEquals("mock-message-3", latest.messages.single().id)
                assertEquals(true, latest.hasMore)
                val older = repository.fetchMessages("mock-conversation-1", before = latest.messages.single().id)
                assertEquals(listOf("mock-message-2", "mock-message-1"), older.messages.map { it.id })
                assertEquals(false, older.hasMore)
                assertNull(app.koin.get<TokenStore>().load())
                assertContains(logs, "--> GET /v1/conversations?book=demian")
                assertContains(logs, "<-- 200 OK GET /v1/conversations?book=demian")
                val response = logs.single { it.startsWith("<-- GET /v1/conversations?book=demian body\n") }
                assertContains(response, "\n    \"conversations\": [\n")
                assertContains(response, "mock-conversation-1")
            } finally {
                app.close()
            }
        }
}
