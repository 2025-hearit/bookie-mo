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
import read.book.bookie.shared.data.auth.Tokens
import read.book.bookie.shared.data.network.engineHttpClientFactory
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.reader.ReaderPreferences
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
        val app =
            koinApplication { modules(appModules() + module { single<Settings> { MapSettings() } }) }
        val koin = app.koin
        assertIs<ReaderViewModel>(koin.get<ReaderViewModel> { parametersOf("demian") })
        assertIs<ConversationViewModel>(koin.get<ConversationViewModel>())
        assertSame(koin.get<ConversationRepository>(), koin.get<ConversationRepository>())
        assertSame(koin.get<BookRepository>(), koin.get<BookRepository>())
        assertSame(koin.get<ReaderPreferences>(), koin.get<ReaderPreferences>())
        assertIs<SettingsTokenStore>(koin.get<TokenStore>())
        assertIs<DevAuthenticator>(koin.get<Authenticator>())
        app.close()
    }

    @Test
    fun `Mock 로그인 후 대화 목록을 조회하고 토큰은 메모리에만 저장한다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine = BookieMockEngine { logs.add(it) }
            val appSettings = MapSettings()
            val mockModules =
                appModules(engineHttpClientFactory(engine), tokenSettings = MapSettings())
            val app =
                koinApplication {
                    modules(mockModules + module { single<Settings> { appSettings } })
                }
            try {
                val repository = app.koin.get<ConversationRepository>()
                assertEquals(
                    listOf("demian", "pride-and-prejudice"),
                    repository.fetchConversations().map { it.bookId },
                )
                assertEquals("크로머", repository.fetchConversations(book = "demian").single().name)
                assertEquals(emptyList(), repository.fetchConversations(book = "unknown"))
                assertEquals(
                    Tokens("mock-access", "mock-refresh"),
                    app.koin.get<TokenStore>().load(),
                )
                assertNull(SettingsTokenStore(appSettings).load())
                assertContains(logs, "--> GET /v1/conversations?book=demian")
                assertContains(logs, "<-- 200 OK GET /v1/conversations?book=demian")
                val response =
                    logs.single { it.startsWith("<-- GET /v1/conversations?book=demian body\n") }
                assertContains(response, "\n    \"conversations\": [\n")
                assertContains(response, "mock-conversation-1")
            } finally {
                app.close()
            }
        }

    @Test
    fun `Mock 대화 요청이 401이면 토큰을 갱신하고 다시 요청한다`() =
        runTest {
            val tokenSettings = MapSettings()
            SettingsTokenStore(tokenSettings).save(Tokens("expired", "mock-refresh"))
            val app =
                koinApplication {
                    modules(appModules(engineHttpClientFactory(BookieMockEngine()), tokenSettings))
                }
            try {
                assertEquals(
                    2,
                    app.koin
                        .get<ConversationRepository>()
                        .fetchConversations()
                        .size,
                )
                assertEquals(
                    Tokens("mock-refreshed-access", "mock-refreshed-refresh"),
                    app.koin.get<TokenStore>().load(),
                )
            } finally {
                app.close()
            }
        }
}
