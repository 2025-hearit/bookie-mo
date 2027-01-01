package read.book.bookie.shared.domain.conversation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

internal interface ConversationRepository {
    suspend fun fetchConversations(book: String? = null): ImmutableList<Conversation>

    suspend fun fetchRecommendedCharacters(): ImmutableList<ConversationRecommendation>

    suspend fun fetchCurrentReadingBook(): ConversationReadingBook?

    suspend fun createConversation(
        bookId: String,
        characterId: String,
    ): Conversation

    suspend fun deleteConversation(conversationId: String)

    suspend fun fetchMessages(
        conversationId: String,
        before: String? = null,
        limit: Int = 30,
    ): ConversationMessagePage

    suspend fun markRead(conversationId: String)

    fun sendMessage(
        conversationId: String,
        clientMessageId: String,
        text: String,
    ): Flow<ConversationSendEvent>
}
