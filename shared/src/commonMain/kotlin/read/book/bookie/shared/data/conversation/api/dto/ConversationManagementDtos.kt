package read.book.bookie.shared.data.conversation.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ConversationCharactersResponse(
    val characters: List<DiscoverableCharacterResponse>,
)

@Serializable
internal data class DiscoverableCharacterResponse(
    val id: String,
    val name: String,
    val book: ConversationBookResponse,
    @SerialName("portrait_url") val portraitUrl: String? = null,
    val color: String? = null,
    val owned: Boolean,
    val tagline: String? = null,
)

@Serializable
internal data class CreateConversationBody(
    val book: String,
    @SerialName("character_id") val characterId: String,
)

@Serializable
internal data class CreateConversationResponse(
    val conversation: ConversationResponse,
    val greeting: ConversationGreetingResponse? = null,
)

@Serializable
internal data class ConversationGreetingResponse(
    val id: String,
)
