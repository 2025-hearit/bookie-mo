package read.book.bookie.shared.data.conversation.api

import kotlinx.serialization.Serializable

@Serializable
internal data class ConversationListResponse(
    val conversations: List<ConversationResponse>,
)
