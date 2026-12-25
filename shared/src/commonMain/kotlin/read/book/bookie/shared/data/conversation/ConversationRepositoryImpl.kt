package read.book.bookie.shared.data.conversation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import read.book.bookie.shared.data.conversation.api.ConversationApi
import read.book.bookie.shared.data.conversation.api.ConversationResponse
import read.book.bookie.shared.data.network.mapDataErrors
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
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

    private fun ConversationResponse.toDomain() =
        Conversation(
            id = id,
            character =
                ConversationCharacter.entries.firstOrNull {
                    it.name.equals(character.id, ignoreCase = true) || it.displayName == character.name
                } ?: ConversationCharacter.UNKNOWN,
            name = character.name,
            bookId = book.id,
            bookTitle = book.title,
            lastMessage = lastMessage?.let { ConversationMessagePreview(it.text, fromUser = it.role == "user") },
            updatedAt = updatedAt,
            unreadCount = unreadCount,
        )
}
