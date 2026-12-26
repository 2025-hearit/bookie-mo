package read.book.bookie.mocknetwork

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

private val prettyJson = Json { prettyPrint = true }

class BookieMockEngine(
    private val log: ((String) -> Unit)? = null,
) : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine =
        MockEngine.create {
            block(this)
            addHandler { request ->
                val path = request.url.encodedPath
                val body =
                    when {
                        request.method != HttpMethod.Get -> {
                            null
                        }

                        path == "/v1/conversations" -> {
                            val book = request.url.parameters["book"]
                            val conversations = mockConversations.filter { book == null || it.bookId() == book }
                            buildJsonObject { put("conversations", JsonArray(conversations)) }
                        }

                        else -> {
                            mockMessages[path]?.let {
                                val limit =
                                    request.url.parameters["limit"]
                                        ?.toIntOrNull()
                                        ?.coerceIn(1, 100) ?: 30
                                messagePage(it, request.url.parameters["before"], limit)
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
                        headers =
                            headersOf(
                                HttpHeaders.ContentType,
                                ContentType.Application.Json.toString(),
                            ),
                    )
                } else {
                    respondError(
                        HttpStatusCode.NotFound,
                        "No mock response configured for ${request.method.value} ${request.url.encodedPath}",
                    )
                }
            }
        }
}

private fun messagePage(
    messages: JsonArray,
    before: String?,
    limit: Int,
) = buildJsonObject {
    val older =
        if (before == null) {
            messages
        } else {
            messages
                .dropWhile {
                    it.jsonObject
                        .getValue("id")
                        .jsonPrimitive.content != before
                }.drop(1)
        }
    put("messages", JsonArray(older.take(limit)))
    put("has_more", older.size > limit)
}

private fun JsonElement.bookId(): String =
    jsonObject
        .getValue("book")
        .jsonObject
        .getValue("id")
        .jsonPrimitive.content

private val mockConversations =
    Json
        .parseToJsonElement(
            """
            [
                {
                    "id": "mock-conversation-1",
                    "book": {"id": "demian", "title": "데미안"},
                    "character": {"id": "kromer", "name": "크로머"},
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
                     "created_at": "2026-12-25T12:30:00Z", "suggestions": ["내일 어디서 볼까?"]},
                    {"id": "mock-message-2", "role": "user", "text": "나중에 나머지 이야기도 해줄게.",
                     "created_at": "2026-12-25T12:29:00Z"},
                    {"id": "mock-message-1", "role": "character", "text": "사과밭에서 무슨 일이 있었어?",
                     "created_at": "2026-12-25T12:28:00Z", "passage": {"quote": "크로머가 내 쪽으로 몸을 기울였다."}}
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
