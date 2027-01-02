package read.book.bookie.mocknetwork

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.writeStringUtf8
import io.ktor.utils.io.writer
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

private val prettyJson = Json { prettyPrint = true }
private val jsonHeaders =
    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

private suspend fun HttpRequestData.readAuthRequestField(name: String): String? =
    try {
        val payload = Json.parseToJsonElement(body.toByteArray().decodeToString()) as? JsonObject
        (payload?.get(name) as? JsonPrimitive)?.takeIf { it.isString }?.content
    } catch (_: SerializationException) {
        null
    }

class BookieMockEngine(
    private val log: ((String) -> Unit)? = null,
) : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine {
        val lock = Mutex()
        var nextConversationId = 3
        val conversations =
            mockConversations
                .associate { conversation ->
                    val path = conversation.messagesPath()
                    path to
                        MockConversation(
                            conversation.jsonObject,
                            MockConversationHistory(
                                conversation.bookId(),
                                mockMessages.getValue(path),
                                conversation.jsonObject
                                    .getValue("unread_count")
                                    .jsonPrimitive.int,
                            ),
                        )
                }.toMutableMap()
        lateinit var engine: HttpClientEngine
        engine =
            MockEngine.create {
                block(this)
                addHandler { request ->
                    val path = request.url.encodedPath
                    if (request.method == HttpMethod.Post) {
                        when (request.url.encodedPath) {
                            "/v1/auth/dev" -> {
                                return@addHandler respond(
                                    content = """{"access_token":"mock-access","refresh_token":"mock-refresh"}""",
                                    headers = jsonHeaders,
                                )
                            }

                            "/v1/auth/google" -> {
                                if (request.readAuthRequestField("id_token") != "mock-google-id-token") {
                                    return@addHandler respondError(HttpStatusCode.Unauthorized)
                                }
                                return@addHandler respond(
                                    content =
                                        """{"access_token":"mock-access","refresh_token":"mock-refresh","user":{"id":"mock-google-user"}}""",
                                    headers = jsonHeaders,
                                )
                            }

                            "/v1/auth/refresh" -> {
                                return@addHandler respond(
                                    content =
                                        """{"access_token":"mock-refreshed-access","refresh_token":"mock-refreshed-refresh","user":{"id":"mock-google-user"}}""",
                                    headers = jsonHeaders,
                                )
                            }

                            "/v1/auth/logout" -> {
                                if (request.readAuthRequestField("refresh_token") !in
                                    setOf(
                                        "mock-refresh",
                                        "mock-refreshed-refresh",
                                    )
                                ) {
                                    return@addHandler respondError(HttpStatusCode.Unauthorized)
                                }
                                return@addHandler respond(content = "")
                            }
                        }
                    }
                    val chat = lock.withLock { conversations[path]?.history }
                    val readConversation =
                        if (request.method == HttpMethod.Post && path.endsWith("/read")) {
                            lock.withLock { conversations["${path.removeSuffix("/read")}/messages"] }
                        } else {
                            null
                        }
                    val requiresAuth =
                        path == "/v1/books" || path == "/v1/characters" || path == "/v1/conversations" ||
                            path.startsWith("/v1/conversations/")
                    if (requiresAuth) {
                        val authorization = request.headers[HttpHeaders.Authorization]
                        if (authorization != "Bearer mock-access" && authorization != "Bearer mock-refreshed-access") {
                            return@addHandler respondError(HttpStatusCode.Unauthorized)
                        }
                    }
                    if (request.method == HttpMethod.Post && chat != null) {
                        val send =
                            parseMockSend(request.body.toByteArray().decodeToString())
                                ?: return@addHandler respondError(HttpStatusCode.BadRequest)
                        val call = "${request.method.value} ${request.url.encodedPathAndQuery}"
                        log?.invoke("--> $call")
                        val events = chat.send(send)
                        log?.invoke("<-- ${HttpStatusCode.OK} $call")
                        val stream =
                            engine
                                .writer(autoFlush = true) {
                                    for (event in events) {
                                        val frame = "event: ${event.name}\ndata: ${event.data}"
                                        log?.invoke("<-- $call $frame")
                                        channel.writeStringUtf8("$frame\n\n")
                                        if (event.name == "phase") delay(350.milliseconds)
                                    }
                                }.channel
                        return@addHandler respond(
                            stream,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType,
                                    ContentType.Text.EventStream.toString(),
                                ),
                        )
                    }
                    if (request.method == HttpMethod.Delete && path.startsWith("/v1/conversations/")) {
                        val deleted = lock.withLock { conversations.remove("$path/messages") }
                        val status = if (deleted != null) HttpStatusCode.NoContent else HttpStatusCode.NotFound
                        return@addHandler respond(content = "", status = status)
                    }
                    if (request.method == HttpMethod.Post && path == "/v1/conversations") {
                        val bookId = request.readAuthRequestField("book")
                        val characterId = request.readAuthRequestField("character_id")
                        if (bookId == null || characterId == null) return@addHandler respondError(HttpStatusCode.BadRequest)
                        val character =
                            mockCharacters
                                .firstOrNull {
                                    it.bookId() == bookId && it.jsonObject
                                        .getValue("id")
                                        .jsonPrimitive.content == characterId
                                }?.jsonObject ?: return@addHandler respondError(HttpStatusCode.NotFound)
                        if (!character.getValue("owned").jsonPrimitive.boolean) {
                            return@addHandler respondError(HttpStatusCode.PaymentRequired)
                        }
                        val body =
                            lock.withLock {
                                val id = "mock-conversation-${nextConversationId++}"
                                val now = Clock.System.now().toString()
                                val greeting =
                                    buildJsonObject {
                                        put("id", "$id-greeting")
                                        put("role", "character")
                                        put("text", "나를 만나러 왔구나.")
                                        put("created_at", now)
                                    }
                                val details =
                                    buildJsonObject {
                                        put("id", id)
                                        put("book", character.getValue("book"))
                                        put("character", character)
                                        put("updated_at", now)
                                        if (characterId == "kromer") put("knows_until", mockKromerChapter)
                                    }
                                val history = MockConversationHistory(bookId, JsonArray(listOf(greeting)), unreadCount = 0)
                                conversations[details.messagesPath()] = MockConversation(details, history)
                                buildJsonObject {
                                    put("conversation", history.summary(details))
                                    put("greeting", greeting)
                                }
                            }
                        return@addHandler respond(content = body.toString(), status = HttpStatusCode.Created, headers = jsonHeaders)
                    }
                    val body =
                        when {
                            readConversation != null -> {
                                readConversation.history.markRead(readConversation.details)
                            }

                            request.method != HttpMethod.Get -> {
                                null
                            }

                            path == "/v1/characters" -> {
                                buildJsonObject { put("characters", mockCharacters) }
                            }

                            path == "/v1/books" -> {
                                mockLibraryBooks
                            }

                            path == "/v1/conversations" -> {
                                val book = request.url.parameters["book"]
                                val snapshot = lock.withLock { conversations.values.toList() }
                                val summaries =
                                    snapshot
                                        .filter { book == null || it.details.bookId() == book }
                                        .map { it.history.summary(it.details) }
                                        .sortedByDescending { Instant.parse(it.getValue("updated_at").jsonPrimitive.content) }
                                buildJsonObject { put("conversations", JsonArray(summaries)) }
                            }

                            else -> {
                                chat?.let {
                                    val limit =
                                        request.url.parameters["limit"]
                                            ?.toIntOrNull()
                                            ?.coerceIn(1, 100) ?: 30
                                    it.page(request.url.parameters["before"], limit)
                                }
                            }
                        }
                    if (body != null) {
                        val call = "${request.method.value} ${request.url.encodedPathAndQuery}"
                        log?.invoke("--> $call")
                        val status = HttpStatusCode.OK
                        log?.invoke("<-- $status $call")
                        log?.invoke("<-- $call body\n${prettyJson.encodeToString(body)}")
                        respond(
                            content = body.toString(),
                            status = status,
                            headers = jsonHeaders,
                        )
                    } else {
                        respondError(
                            HttpStatusCode.NotFound,
                            "No mock response configured for ${request.method.value} ${request.url.encodedPath}",
                        )
                    }
                }
            }
        return engine
    }
}

private fun JsonElement.messagesPath(): String = "/v1/conversations/${jsonObject.getValue("id").jsonPrimitive.content}/messages"

private fun JsonElement.bookId(): String =
    jsonObject
        .getValue("book")
        .jsonObject
        .getValue("id")
        .jsonPrimitive.content

private data class MockConversation(
    val details: JsonObject,
    val history: MockConversationHistory,
)

private val mockLibraryBooks =
    Json
        .parseToJsonElement(
            """
            [
                {"book":"pride-and-prejudice","author":"제인 오스틴","status":"reading","progress":{"read_at":"2026-12-24T09:00:00Z"}},
                {"book":"demian","author":"헤르만 헤세","status":"reading","progress":{"read_at":"2026-12-25T12:30:00Z"}},
                {"book":"frankenstein","author":"메리 셸리","status":"finished","progress":{"read_at":"2026-12-26T09:00:00Z"}},
                {"book":"metamorphosis","author":"프란츠 카프카","status":"not_started","progress":null}
            ]
            """.trimIndent(),
        ).jsonArray

private val mockCharacters =
    Json
        .parseToJsonElement(
            """
            [
                {"id":"kromer","name":"크로머","book":{"id":"demian","title":"데미안"},"owned":true},
                {"id":"elizabeth","name":"엘리자베스","book":{"id":"pride-and-prejudice","title":"오만과 편견"},"owned":true},
                {"id":"demian","name":"데미안","book":{"id":"demian","title":"데미안"},"owned":true,
                 "tagline":"새는 알을 깨고 나온다. 너는 어떤 알 속에 있니?"},
                {"id":"gregor","name":"그레고르","book":{"id":"metamorphosis","title":"변신"},"owned":false},
                {"id":"ishmael","name":"이슈메일","book":{"id":"moby-dick","title":"모비 딕"},"owned":false},
                {"id":"creature","name":"피조물","book":{"id":"frankenstein","title":"프랑켄슈타인"},
                 "portrait_url":null,"color":"#6251b4","owned":true}
            ]
            """.trimIndent(),
        ).jsonArray

private val mockKromerChapter =
    buildJsonObject {
        put("chapter", 1)
        put("title", "다리 밑")
    }

private val mockConversations =
    Json
        .parseToJsonElement(
            """
            [
                {
                    "id": "mock-conversation-1",
                    "book": {"id": "demian", "title": "데미안"},
                    "character": {"id": "kromer", "name": "크로머"},
                    "knows_until": $mockKromerChapter,
                    "origin": {"quote": "크로머가 내 쪽으로 몸을 기울였다. “그거 정말이야?”"},
                    "last_message": {"role": "character", "text": "그 얘기는 내일 이어서 하자."},
                    "unread_count": 2,
                    "updated_at": "2026-12-25T12:30:00Z"
                },
                {
                    "id": "mock-conversation-2",
                    "book": {"id": "pride-and-prejudice", "title": "오만과 편견"},
                    "character": {"id": "elizabeth", "name": "엘리자베스"},
                    "last_message": {"role": "user", "text": "첫인상이 달라진 계기가 있었나요?"},
                    "unread_count": 0,
                    "updated_at": "2026-12-24T10:00:00Z"
                }
            ]
            """.trimIndent(),
        ).jsonArray

private val mockMessages =
    Json
        .parseToJsonElement(
            """
            {
                "/v1/conversations/mock-conversation-1/messages": [
                    {"id": "mock-message-3", "role": "character", "text": "그 얘기는 내일 이어서 하자.",
                     "created_at": "2026-12-25T12:30:00Z",
                     "suggestions": ["사실 거짓말이었어", "왜 날 시험해?", "싱클레어라면 뭐라고 할까?"]},
                    {"id": "mock-message-2", "role": "user", "text": "나중에 나머지 이야기도 해줄게.",
                     "created_at": "2026-12-25T12:29:00Z"},
                    {"id": "mock-message-1", "role": "character", "text": "사과밭에서 무슨 일이 있었어?",
                     "created_at": "2026-12-25T12:28:00Z"}
                ],
                "/v1/conversations/mock-conversation-2/messages": [
                    {"id": "mock-message-5", "role": "user", "text": "첫인상이 달라진 계기가 있었나요?",
                     "created_at": "2026-12-24T10:00:00Z"},
                    {"id": "mock-message-4", "role": "character", "text": "처음에 알지 못했던 면을 보게 됐어요.",
                     "created_at": "2026-12-24T09:59:00Z"}
                ]
            }
            """.trimIndent(),
        ).jsonObject
        .mapValues { (_, messages) -> messages.jsonArray }
