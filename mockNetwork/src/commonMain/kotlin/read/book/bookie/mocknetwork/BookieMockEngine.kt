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

private val prettyJson = Json { prettyPrint = true }
private val jsonHeaders =
    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

class BookieMockEngine(
    private val log: ((String) -> Unit)? = null,
) : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine =
        MockEngine.create {
            block(this)
            addHandler { request ->
                if (request.method == HttpMethod.Post) {
                    when (request.url.encodedPath) {
                        "/v1/auth/dev" -> {
                            return@addHandler respond(
                                content = """{"access_token":"mock-access","refresh_token":"mock-refresh"}""",
                                headers = jsonHeaders,
                            )
                        }

                        "/v1/auth/refresh" -> {
                            return@addHandler respond(
                                content = """{"access_token":"mock-refreshed-access","refresh_token":"mock-refreshed-refresh"}""",
                                headers = jsonHeaders,
                            )
                        }
                    }
                }
                if (request.method == HttpMethod.Get && request.url.encodedPath == "/v1/conversations") {
                    val authorization = request.headers[HttpHeaders.Authorization]
                    if (authorization != "Bearer mock-access" && authorization != "Bearer mock-refreshed-access") {
                        return@addHandler respondError(HttpStatusCode.Unauthorized)
                    }
                    val call = "${request.method.value} ${request.url.encodedPathAndQuery}"
                    log?.invoke("--> $call")
                    val book = request.url.parameters["book"]
                    val conversations =
                        mockConversations.filter { book == null || it.bookId() == book }
                    val body =
                        buildJsonObject {
                            put("conversations", JsonArray(conversations))
                        }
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
