package read.book.bookie.shared.domain.conversation

import kotlinx.collections.immutable.ImmutableList

internal interface ConversationRepository {
    suspend fun fetchConversations(): ImmutableList<Conversation>
}
