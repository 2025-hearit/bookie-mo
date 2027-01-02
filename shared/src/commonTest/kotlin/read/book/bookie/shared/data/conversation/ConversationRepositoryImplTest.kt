package read.book.bookie.shared.data.conversation

import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import read.book.bookie.shared.data.auth.AuthApi
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.auth.Tokens
import read.book.bookie.shared.data.book.BookApi
import read.book.bookie.shared.data.conversation.api.ConversationApi
import read.book.bookie.shared.data.network.ApiConfig
import read.book.bookie.shared.data.network.apiHttpClient
import read.book.bookie.shared.data.network.plainHttpClient
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationChapter
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessagePreview
import read.book.bookie.shared.domain.conversation.ConversationPhase
import read.book.bookie.shared.domain.conversation.ConversationReadingBook
import read.book.bookie.shared.domain.conversation.ConversationSendEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ConversationRepositoryImplTest {
    @Test
    fun `서재에서 읽는 중인 책 중 마지막으로 읽은 책을 가져온다`() =
        runTest {
            withRepository(
                expectedPath = "/v1/books",
                response =
                    """
                    [
                      {"book":"pride","status":"reading","progress":{"read_at":"2026-12-22T00:00:00Z"}},
                      {"book":"demian","author":"헤르만 헤세","status":"reading","progress":{"read_at":"2026-12-24T00:00:00Z"}},
                      {"book":"finished","status":"finished","progress":{"read_at":"2026-12-25T00:00:00Z"}},
                      {"book":"new","status":"not_started","progress":null}
                    ]
                    """.trimIndent(),
            ) { repository ->
                assertEquals(ConversationReadingBook("demian", "헤르만 헤세"), repository.fetchCurrentReadingBook())
            }
        }

    @Test
    fun `액세스 토큰을 붙여 전체 대화를 불러오고 응답 순서를 유지한다`() =
        runTest {
            withRepository(
                response =
                    """
                    {"conversations":[
                      {"id":"c2","book":{"id":"demian","title":"데미안"},
                       "character":{"id":"dEmian","name":"크로머","avatar_url":"https://files.test/avatar"},
                       "last_message":{"role":"reader","text":"안녕","at":"2026-12-25T09:40:00+09:00"},
                       "knows_until":{"chapter":1,"title":"다리 밑"},"origin":{"quote":"인용 문장"},
                       "unread_count":2,"created_at":"2026-12-24T09:41:00+09:00","updated_at":"2026-12-25T09:41:00+09:00","turns_left":12},
                      {"id":"c1","book":{"id":"story","title":"이야기"},
                       "character":{"id":"mina","name":"크로머"},
                       "unread_count":0,"created_at":"2026-12-23T11:00:00Z","updated_at":"2026-12-24T11:00:00Z","turns_left":12}
                    ]}
                    """.trimIndent(),
            ) { repository ->
                val conversations = repository.fetchConversations()
                assertEquals(listOf("c2", "c1"), conversations.map { it.id })
                val first = conversations.first()
                assertEquals("demian", first.bookId)
                assertEquals("데미안", first.bookTitle)
                assertEquals("크로머", first.name)
                assertEquals(ConversationCharacter.DEMIAN, first.character)
                assertEquals("dEmian", first.characterId)
                assertEquals("https://files.test/avatar", first.avatarUrl)
                assertEquals(ConversationChapter(1, "다리 밑"), first.knowsUntil)
                assertEquals("인용 문장", first.originQuote)
                assertEquals(
                    ConversationMessagePreview("안녕", fromUser = true, at = Instant.parse("2026-12-25T00:40:00Z")),
                    first.lastMessage,
                )
                assertEquals(2, first.unreadCount)
                assertEquals(Instant.parse("2026-12-25T00:41:00Z"), first.updatedAt)
                assertEquals(ConversationCharacter.UNKNOWN, conversations[1].character)
                assertNull(conversations[1].lastMessage)
                assertNull(conversations[1].knowsUntil)
                assertNull(conversations[1].originQuote)
            }
        }

    @Test
    fun `unread_count가 생략된 대화는 읽지 않은 메시지 수를 0으로 처리한다`() =
        runTest {
            withRepository(
                response =
                    """
                    {"conversations":[
                      {"id":"c1","book":{"id":"demian","title":"데미안"},
                       "character":{"id":"kromer","name":"크로머"},
                       "updated_at":"2026-12-24T10:00:00Z"}
                    ]}
                    """.trimIndent(),
            ) { repository ->
                assertEquals(0, repository.fetchConversations().single().unreadCount)
            }
        }

    @Test
    fun `book을 전달하면 쿼리에 넣고 빈 배열을 반환한다`() =
        runTest {
            val book = "book / 한글"
            withRepository(
                response = """{"conversations":[]}""",
                expectedParameters = mapOf("book" to book),
            ) { repository ->
                assertTrue(repository.fetchConversations(book).isEmpty())
            }
        }

    @Test
    fun `대화 ID와 페이지 커서를 전송하고 최신순 메시지와 응답 정보를 매핑한다`() =
        runTest {
            val before = "cursor / 한글"
            withRepository(
                response =
                    """
                    {"messages":[
                      {"id":"m3","role":"character","text":"또 보자.","created_at":"2026-12-25T12:30:00Z",
                       "passage":{"range":{"start":"a","end":"b"},"quote":"인용 문장"},"suggestions":["언제 볼까?"]},
                      {"id":"m2","role":"user","text":"안녕","passage":null,"suggestions":null},
                      {"id":"m1","role":"character","text":"첫 메시지"}
                    ],"has_more":true}
                    """.trimIndent(),
                expectedPath = "/v1/conversations/c%2F1/messages",
                expectedParameters = mapOf("before" to before, "limit" to "3"),
            ) { repository ->
                val page = repository.fetchMessages("c/1", before = before, limit = 3)
                assertTrue(page.hasMore)
                assertEquals(listOf("m3", "m2", "m1"), page.messages.map { it.id })
                assertEquals(listOf(false, true, false), page.messages.map { it.fromUser })
                assertEquals("또 보자.", page.messages.first().text)
                assertEquals("인용 문장", page.messages.first().quote)
                assertEquals(listOf("언제 볼까?"), page.messages.first().suggestions)
                assertNull(page.messages[1].quote)
                assertTrue(page.messages[1].suggestions.isEmpty())
                assertTrue(page.messages[2].suggestions.isEmpty())
            }
        }

    @Test
    fun `서버 오류와 잘못된 응답은 DataError로 전달한다`() =
        runTest {
            withRepository(
                response = "",
                status = HttpStatusCode.InternalServerError,
            ) { repository ->
                assertEquals(
                    500,
                    assertFailsWith<DataError.Http> { repository.fetchConversations() }.status,
                )
            }
            withRepository(response = """{"conversations":[{"id":"c1"}]}""") { repository ->
                assertFailsWith<DataError.InvalidData> { repository.fetchConversations() }
            }
            withRepository(
                response = "unexpected response",
                contentType = "text/plain",
            ) { repository ->
                assertFailsWith<DataError.InvalidData> { repository.fetchConversations() }
            }
        }

    @Test
    fun `인증된 POST로 JSON을 보내고 SSE 단계와 답변과 턴을 순서대로 전달한다`() =
        runTest {
            withSendResponse(
                """
                : heartbeat

                event: future_event
                data: {}

                event: phase
                data: {"phase":"future_phase"}

                event: phase
                data: {"phase":"thinking"}

                event: phase
                data: {"phase":"checking"}

                event: message
                data: {"id":"reply","role":"character","text":"답변","reply_to":"client-123",
                data: "suggestions":["추천"],"card":{"scene_id":"scene-1","text":"장면"},"crisis":true}

                event: quota
                data: {"book":"book-1","turns_left":9}

                event: done
                data: {}
                """.trimIndent().replace("\n", "\r\n") + "\r\n\r\n",
            ) { repository ->
                val events = repository.sendMessage("c/1", "client-123", "질문").toList()
                assertEquals(4, events.size)
                assertEquals(ConversationSendEvent.Phase(ConversationPhase.THINKING), events[0])
                assertEquals(ConversationSendEvent.Phase(ConversationPhase.CHECKING), events[1])
                val message = assertIs<ConversationSendEvent.Reply>(events[2]).message
                assertEquals("client-123", message.replyTo)
                assertEquals(listOf("추천"), message.suggestions)
                assertEquals("scene-1", message.card?.sceneId)
                assertTrue(message.crisis)
                assertEquals(ConversationSendEvent.Quota(9), events[3])
            }
        }

    @Test
    fun `HTTP 오류와 스트림 오류를 매핑하고 done 전에 연결이 닫히면 실패한다`() =
        runTest {
            withSendResponse(
                """{"status":409,"detail":"processing"}""",
                HttpStatusCode.Conflict,
                "application/problem+json",
            ) { repository ->
                val error =
                    assertFailsWith<DataError.Http> {
                        repository
                            .sendMessage(
                                "c/1",
                                "client-123",
                                "질문",
                            ).toList()
                    }
                assertEquals(409, error.status)
            }
            withSendResponse("event: error\ndata: {\"status\":500,\"detail\":\"failed\"}\n\n") { repository ->
                val error =
                    assertFailsWith<DataError.Http> {
                        repository
                            .sendMessage(
                                "c/1",
                                "client-123",
                                "질문",
                            ).toList()
                    }
                assertEquals(500, error.status)
            }
            withSendResponse(
                "event: message\ndata: {\"id\":\"reply\",\"role\":\"character\",\"text\":\"답\",\"reply_to\":\"client-123\"}\n\n",
            ) { repository ->
                val events = mutableListOf<ConversationSendEvent>()
                assertFailsWith<DataError.Network> {
                    repository
                        .sendMessage(
                            "c/1",
                            "client-123",
                            "질문",
                        ).toList(events)
                }
                assertEquals(
                    "reply",
                    assertIs<ConversationSendEvent.Reply>(events.single()).message.id,
                )
            }
        }

    @Test
    fun `개행 없이 바이트 상한을 넘는 SSE 줄은 잘못된 응답으로 처리한다`() =
        runTest {
            withSendResponse("data: " + "가".repeat(22_000)) { repository ->
                assertFailsWith<DataError.InvalidData> {
                    repository
                        .sendMessage(
                            "c/1",
                            "client-123",
                            "질문",
                        ).toList()
                }
            }
        }

    @Test
    fun `여러 줄이 이벤트 전체 상한을 넘으면 잘못된 응답으로 처리한다`() =
        runTest {
            val line = "data: " + "a".repeat(40 * 1024) + "\n"
            withSendResponse("event: future_event\n" + line.repeat(7) + "\n") { repository ->
                assertFailsWith<DataError.InvalidData> {
                    repository
                        .sendMessage(
                            "c/1",
                            "client-123",
                            "질문",
                        ).toList()
                }
            }
        }

    private suspend fun withSendResponse(
        response: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        contentType: String = "text/event-stream; charset=utf-8",
        test: suspend (ConversationRepositoryImpl) -> Unit,
    ) = withRepository(
        response = response,
        expectedPath = "/v1/conversations/c%2F1/messages",
        expectedBody =
            buildJsonObject {
                put("client_message_id", "client-123")
                put("text", "질문")
            },
        status = status,
        contentType = contentType,
        test = test,
    )

    private suspend fun withRepository(
        response: String,
        expectedPath: String = "/v1/conversations",
        expectedParameters: Map<String, String> = emptyMap(),
        expectedBody: JsonObject? = null,
        status: HttpStatusCode = HttpStatusCode.OK,
        contentType: String = "application/json",
        test: suspend (ConversationRepositoryImpl) -> Unit,
    ) {
        val engine =
            MockEngine { request ->
                assertEquals(
                    if (expectedBody == null) HttpMethod.Get else HttpMethod.Post,
                    request.method,
                )
                assertEquals(expectedPath, request.url.encodedPath)
                assertEquals("Bearer test-access", request.headers[HttpHeaders.Authorization])
                if (expectedBody != null) {
                    assertEquals("text/event-stream", request.headers[HttpHeaders.Accept])
                    val timeout = request.getCapabilityOrNull(HttpTimeoutCapability)
                    assertEquals(120_000L, timeout?.requestTimeoutMillis)
                    assertEquals(120_000L, timeout?.socketTimeoutMillis)
                    assertEquals(
                        expectedBody,
                        Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
                    )
                }
                assertEquals(
                    expectedParameters,
                    request.url.parameters
                        .entries()
                        .associate { it.key to it.value.single() },
                )
                respond(response, status, headersOf(HttpHeaders.ContentType, contentType))
            }
        val config = ApiConfig(baseUrl = "https://api.test/", devUserName = "dev")
        val store =
            SettingsTokenStore(MapSettings()).also {
                it.save(
                    Tokens(
                        "test-access",
                        "test-refresh",
                    ),
                )
            }
        try {
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), { error("A test token is already stored") }, store)
                apiHttpClient(config, session, engine).use { authenticated ->
                    test(ConversationRepositoryImpl(ConversationApi(authenticated), BookApi(authenticated, plain), MapSettings()))
                }
            }
        } finally {
            engine.close()
        }
    }
}
