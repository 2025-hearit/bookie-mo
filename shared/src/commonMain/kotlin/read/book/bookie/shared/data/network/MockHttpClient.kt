package read.book.bookie.shared.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import read.book.bookie.shared.data.conversation.api.ConversationBookResponse
import read.book.bookie.shared.data.conversation.api.ConversationCharacterResponse
import read.book.bookie.shared.data.conversation.api.ConversationListResponse
import read.book.bookie.shared.data.conversation.api.ConversationResponse
import read.book.bookie.shared.data.conversation.api.LastMessageResponse
import kotlin.time.Instant

internal val mockHttpClientFactory: HttpClientFactory = { _, configure ->
    HttpClient(MockEngine) {
        configure(this)
        engine {
            addHandler { request ->
                if (request.method == HttpMethod.Get && request.url.encodedPath == "/v1/conversations") {
                    val book = request.url.parameters["book"]
                    val conversations =
                        if (book == null) mockConversations else mockConversations.filter { it.book.id == book }
                    respond(
                        content = BookieJson.encodeToString(ConversationListResponse(conversations)),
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
}

private val mockConversations =
    listOf(
        ConversationResponse(
            id = "mock-conversation-1",
            book = ConversationBookResponse(id = "demian", title = "데미안"),
            character = ConversationCharacterResponse(id = "kromer", name = "크로머"),
            lastMessage = LastMessageResponse(role = "character", text = "그 얘기는 내일 이어서 하자."),
            unreadCount = 2,
            updatedAt = Instant.parse("2026-12-25T12:30:00Z"),
        ),
        ConversationResponse(
            id = "mock-conversation-2",
            book = ConversationBookResponse(id = "pride-and-prejudice", title = "오만과 편견"),
            character = ConversationCharacterResponse(id = "elizabeth", name = "엘리자베스"),
            lastMessage = LastMessageResponse(role = "user", text = "첫인상이 달라진 계기가 있었나요?"),
            unreadCount = 0,
            updatedAt = Instant.parse("2026-12-24T10:00:00Z"),
        ),
    )
