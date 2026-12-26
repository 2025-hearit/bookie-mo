package read.book.bookie.shared.data.conversation.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.appendPathSegments

internal class ConversationApi(
    private val client: HttpClient,
) {
    suspend fun getConversations(book: String?): ConversationListResponse =
        client
            .get("v1/conversations") {
                if (book != null) parameter("book", book)
            }.body()

    suspend fun getMessages(
        conversationId: String,
        before: String?,
        limit: Int,
    ): ConversationMessagesResponse =
        client
            .get("v1/conversations") {
                url { appendPathSegments(conversationId, "messages", encodeSlash = true) }
                parameter("before", before)
                parameter("limit", limit)
            }.body()
}
