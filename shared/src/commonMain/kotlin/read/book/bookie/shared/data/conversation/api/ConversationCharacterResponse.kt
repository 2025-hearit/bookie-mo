package read.book.bookie.shared.data.conversation.api

import kotlinx.serialization.Serializable

@Serializable
internal data class ConversationCharacterResponse(
    val id: String,
    val name: String,
)
