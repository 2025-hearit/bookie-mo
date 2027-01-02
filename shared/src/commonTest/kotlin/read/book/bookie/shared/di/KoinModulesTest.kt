package read.book.bookie.shared.di

import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import read.book.bookie.mocknetwork.BookieMockEngine
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.BackendDevelopmentSignIn
import read.book.bookie.shared.data.auth.DevelopmentSignIn
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.TokenStore
import read.book.bookie.shared.data.auth.Tokens
import read.book.bookie.shared.data.book.DefaultBookRepository
import read.book.bookie.shared.data.network.engineHttpClientFactory
import read.book.bookie.shared.data.reader.SettingsReaderPreferences
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.conversation.ConversationSendEvent
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.domain.reader.SavedPosition
import read.book.bookie.shared.presentation.conversation.ConversationDetailViewModel
import read.book.bookie.shared.presentation.conversation.ConversationViewModel
import read.book.bookie.shared.presentation.reader.ReaderViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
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
        assertIs<ConversationDetailViewModel>(
            koin.get<ConversationDetailViewModel> {
                parametersOf(
                    "conversation-1",
                    {},
                )
            },
        )
        assertSame(koin.get<ConversationRepository>(), koin.get<ConversationRepository>())
        assertIs<DefaultBookRepository>(koin.get<BookRepository>())
        assertIs<SettingsReaderPreferences>(koin.get<ReaderPreferences>())
        assertIs<SettingsTokenStore>(koin.get<TokenStore>())
        assertIs<BackendDevelopmentSignIn>(koin.get<DevelopmentSignIn>())
        app.close()
    }

    @Test
    fun `리더 ViewModel은 로그인 계정이 저장한 책갈피만 불러온다`() {
        val app =
            koinApplication { modules(appModules() + module { single<Settings> { MapSettings() } }) }
        try {
            val koin = app.koin
            val saved = SavedPosition("c1-p003", 2)
            koin
                .get<ReaderPreferences> { parametersOf("first-user") }
                .saveBookmarks("demian", listOf(saved))
            val first = koin.get<ReaderViewModel> { parametersOf("demian", "first-user") }
            val second = koin.get<ReaderViewModel> { parametersOf("demian", "second-user") }

            assertEquals(listOf(saved), first.state.value.bookmarks)
            assertEquals(emptyList(), second.state.value.bookmarks)
        } finally {
            app.close()
        }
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
                val conversations = repository.fetchConversations()
                assertEquals(
                    listOf("demian", "pride-and-prejudice"),
                    conversations.map { it.bookId },
                    logs.joinToString("\n"),
                )
                assertEquals("크로머", repository.fetchConversations(book = "demian").single().name)
                assertEquals(emptyList(), repository.fetchConversations(book = "unknown"))
                val latest = repository.fetchMessages("mock-conversation-1", limit = 1)
                assertEquals("mock-message-3", latest.messages.single().id)
                assertEquals(true, latest.hasMore)
                val older =
                    repository.fetchMessages(
                        "mock-conversation-1",
                        before = latest.messages.single().id,
                    )
                assertEquals(
                    listOf("mock-message-2", "mock-message-1"),
                    older.messages.map { it.id },
                )
                assertEquals(false, older.hasMore)
                assertEquals(
                    2,
                    repository
                        .fetchConversations()
                        .first { it.id == "mock-conversation-1" }
                        .unreadCount,
                )
                repository.markRead("mock-conversation-1")
                assertEquals(
                    0,
                    repository
                        .fetchConversations()
                        .first { it.id == "mock-conversation-1" }
                        .unreadCount,
                )
                assertContains(logs, "--> POST /v1/conversations/mock-conversation-1/read")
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
    fun `Mock 추천 인물과 대화를 시작하고 삭제하면 서버 목록에도 반영된다`() =
        runTest {
            val engine = engineHttpClientFactory(BookieMockEngine())
            val modules = appModules(engine, tokenSettings = MapSettings())
            val app =
                koinApplication { modules(modules + module { single<Settings> { MapSettings() } }) }
            try {
                val repository = app.koin.get<ConversationRepository>()
                val characters = repository.fetchRecommendedCharacters()
                assertEquals(false, characters.single { it.characterId == "gregor" }.owned)
                val recommended = characters.single { it.characterId == "creature" }

                val created =
                    repository.createConversation(recommended.bookId, recommended.characterId)
                assertEquals("피조물", created.name)
                assertEquals("creature", created.characterId)
                val reopened = repository.fetchConversations(book = recommended.bookId).single()
                assertEquals(created.id, reopened.id)
                assertNotNull(created.greetingId)
                assertEquals(created.greetingId, reopened.greetingId)
                assertNotNull(created.lastMessage?.at)
                val greeting = repository.fetchMessages(created.id).messages.single()
                assertEquals(greeting.id, created.greetingId)
                assertEquals("나를 만나러 왔구나.", greeting.text)

                repository.deleteConversation(created.id)
                assertEquals(emptyList(), repository.fetchConversations(book = recommended.bookId))
            } finally {
                app.close()
            }
        }

    @Test
    fun `Android Mock에서 Google 로그인과 로그아웃이 인증 API를 거친다`() =
        runTest {
            val engine = engineHttpClientFactory(BookieMockEngine())
            val tokenStore = SettingsTokenStore(MapSettings())
            val modules =
                appModules(engine, allowDevelopmentSignIn = false, tokenStore = tokenStore)
            val app =
                koinApplication {
                    modules(modules + module { single<Settings> { MapSettings() } })
                }
            try {
                val session = app.koin.get<AuthSession>()
                assertNull(session.getOrRestoreCredentials())
                session.signInWithGoogle("mock-google-id-token")
                assertEquals("mock-google-user", tokenStore.load()?.accountId)
                assertEquals(
                    2,
                    app.koin
                        .get<ConversationRepository>()
                        .fetchConversations()
                        .size,
                )
                assertNotNull(session.signOut()).join()
                assertNull(tokenStore.load())
                assertFailsWith<DataError.Http> {
                    app.koin.get<ConversationRepository>().fetchConversations()
                }
            } finally {
                app.close()
            }
        }

    @Test
    fun `Mock 대화 요청이 401이면 토큰을 갱신하고 다시 요청한다`() =
        runTest {
            val tokenSettings = MapSettings()
            SettingsTokenStore(tokenSettings).save(Tokens("expired", "mock-refresh"))
            val modules = appModules(engineHttpClientFactory(BookieMockEngine()), tokenSettings)
            val app =
                koinApplication { modules(modules + module { single<Settings> { MapSettings() } }) }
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

    @Test
    fun `Mock SSE에서 실패한 전송은 같은 ID로 성공하고 다시 보내도 기록과 턴이 한 번만 변경된다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine = BookieMockEngine { logs.add(it) }
            val mockModules =
                appModules(engineHttpClientFactory(engine), tokenSettings = MapSettings())
            val app =
                koinApplication { modules(mockModules + module { single<Settings> { MapSettings() } }) }
            try {
                val repository = app.koin.get<ConversationRepository>()
                val conversationId = "mock-conversation-1"
                val id = "mock-retry-1"
                val text = "재시도 테스트"
                val before = repository.fetchMessages(conversationId).messages
                val summaryBefore = repository.fetchConversations(book = "demian").single()
                assertFailsWith<DataError.Http> {
                    repository.sendMessage(conversationId, id, text).toList()
                }
                assertEquals(before, repository.fetchMessages(conversationId).messages)
                assertEquals(summaryBefore, repository.fetchConversations(book = "demian").single())

                val sent = repository.sendMessage(conversationId, id, text).toList()
                assertEquals(2, sent.filterIsInstance<ConversationSendEvent.Phase>().size)
                val summaryAfter = repository.fetchConversations(book = "demian").single()
                val reply = sent.filterIsInstance<ConversationSendEvent.Reply>().single().message
                assertEquals(reply.text, summaryAfter.lastMessage?.text)
                assertEquals(false, summaryAfter.lastMessage?.fromUser)
                assertNotEquals(summaryBefore.updatedAt, summaryAfter.updatedAt)
                val replayed = repository.sendMessage(conversationId, id, text).toList()
                assertEquals(sent.takeLast(2), replayed)
                assertEquals(summaryAfter, repository.fetchConversations(book = "demian").single())

                val history = repository.fetchMessages(conversationId).messages
                assertEquals(before.size + 2, history.size)
                assertEquals(id, history[0].replyTo)
                assertEquals(id, history[1].clientMessageId)
                assertEquals(
                    Tokens("mock-access", "mock-refresh"),
                    app.koin.get<TokenStore>().load(),
                )

                val call = "POST /v1/conversations/$conversationId/messages"
                val prefix = "<-- $call event: "
                val responseLogs = logs.filter { it.startsWith(prefix) || it == "<-- 200 OK $call" }
                assertEquals(
                    listOf("200 OK", "phase", "phase", "error") +
                        listOf("200 OK", "phase", "phase", "message", "quota", "done") +
                        listOf("200 OK", "message", "quota", "done"),
                    responseLogs.map {
                        if (it.startsWith(prefix)) {
                            it
                                .removePrefix(prefix)
                                .substringBefore('\n')
                        } else {
                            "200 OK"
                        }
                    },
                )
                assertContains(responseLogs, "${prefix}phase\ndata: {\"phase\":\"thinking\"}")
                assertContains(
                    responseLogs.first { it.startsWith("${prefix}message\n") },
                    "\"reply_to\":\"$id\"",
                )
            } finally {
                app.close()
            }
        }
}
