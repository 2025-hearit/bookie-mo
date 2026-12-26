package read.book.bookie.shared.data.conversation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import read.book.bookie.shared.data.conversation.api.ConversationApi
import read.book.bookie.shared.data.conversation.api.ConversationResponse
import read.book.bookie.shared.data.network.mapDataErrors
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationMessagePreview
import read.book.bookie.shared.domain.conversation.ConversationRepository

internal class ConversationRepositoryImpl(
    private val api: ConversationApi,
) : ConversationRepository {
    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> =
        mapDataErrors {
            api
                .getConversations(book)
                .conversations
                .map { it.toDomain() }
                .toImmutableList()
        }

    override suspend fun fetchMessages(
        conversationId: String,
        before: String?,
        limit: Int,
    ): ConversationMessagePage =
        mapDataErrors {
            val response = api.getMessages(conversationId, before, limit)
            ConversationMessagePage(
                messages =
                    response.messages
                        .map {
                            ConversationMessage(
                                id = it.id,
                                text = it.text,
                                fromUser = it.role == "user",
                                quote = it.passage?.quote,
                                suggestions = it.suggestions.orEmpty().toImmutableList(),
                            )
                        }.toImmutableList(),
                hasMore = response.hasMore,
            )
        }

    private fun ConversationResponse.toDomain() =
        Conversation(
            id = id,
            character =
                ConversationCharacter.entries.firstOrNull {
                    it.name.equals(character.id, ignoreCase = true)
                } ?: ConversationCharacter.UNKNOWN,
            name = character.name,
            bookId = book.id,
            bookTitle = book.title,
            lastMessage =
                lastMessage?.let {
                    ConversationMessagePreview(
                        it.text,
                        fromUser = it.role == "user",
                    )
                },
            updatedAt = updatedAt,
            unreadCount = unreadCount,
        )
}
