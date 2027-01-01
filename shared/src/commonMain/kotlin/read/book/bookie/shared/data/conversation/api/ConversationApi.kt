package read.book.bookie.shared.data.conversation.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.accept
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import read.book.bookie.shared.data.conversation.api.dto.ConversationCharactersResponse
import read.book.bookie.shared.data.conversation.api.dto.ConversationListResponse
import read.book.bookie.shared.data.conversation.api.dto.ConversationMessagesResponse
import read.book.bookie.shared.data.conversation.api.dto.ConversationSendBody
import read.book.bookie.shared.data.conversation.api.dto.CreateConversationBody
import read.book.bookie.shared.data.conversation.api.dto.CreateConversationResponse
import read.book.bookie.shared.data.conversation.api.sse.ConversationSseEvent
import read.book.bookie.shared.data.conversation.api.sse.readConversationEvent

internal class ConversationApi(
    private val client: HttpClient,
) {
    suspend fun getConversations(book: String?): ConversationListResponse =
        client
            .get("v1/conversations") {
                if (book != null) parameter("book", book)
            }.body()

    suspend fun getCharacters(): ConversationCharactersResponse = client.get("v1/characters").body()

    suspend fun createConversation(body: CreateConversationBody): CreateConversationResponse =
        client
            .post("v1/conversations") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }.body()

    suspend fun deleteConversation(conversationId: String) {
        client.delete("v1/conversations") {
            url { appendPathSegments(conversationId, encodeSlash = true) }
        }
    }

    suspend fun markRead(conversationId: String) {
        client.post("v1/conversations") {
            url { appendPathSegments(conversationId, "read", encodeSlash = true) }
        }
    }

    suspend fun getMessages(
        conversationId: String,
        before: String?,
        limit: Int,
    ): ConversationMessagesResponse =
        client
            .get("v1/conversations") {
                messagesPath(conversationId)
                parameter("before", before)
                parameter("limit", limit)
            }.body()

    fun postMessage(
        conversationId: String,
        body: ConversationSendBody,
    ): Flow<ConversationSseEvent> =
        channelFlow {
            client
                .preparePost("v1/conversations") {
                    messagesPath(conversationId)
                    contentType(ContentType.Application.Json)
                    accept(ContentType.Text.EventStream)
                    setBody(body)
                    timeout {
                        requestTimeoutMillis = 120_000
                        socketTimeoutMillis = 120_000
                    }
                }.execute { response ->
                    check(
                        response.contentType()?.withoutParameters() == ContentType.Text.EventStream,
                    )
                    val channel = response.bodyAsChannel()
                    while (true) {
                        val event = channel.readConversationEvent() ?: break
                        send(event)
                        if (event == ConversationSseEvent.Done || event is ConversationSseEvent.Error) break
                    }
                }
        }.buffer(Channel.RENDEZVOUS)

    private fun HttpRequestBuilder.messagesPath(conversationId: String) {
        url { appendPathSegments(conversationId, "messages", encodeSlash = true) }
    }
}
