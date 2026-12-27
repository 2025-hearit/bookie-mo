package read.book.bookie.shared.data.conversation.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

internal class ConversationApi(
    private val client: HttpClient,
) {
    suspend fun getConversations(book: String?): ConversationListResponse =
        client
            .get("v1/conversations") {
                if (book != null) parameter("book", book)
            }.body()
}
