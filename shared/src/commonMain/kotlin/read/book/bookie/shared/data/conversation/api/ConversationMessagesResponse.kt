package read.book.bookie.shared.data.conversation.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ConversationMessagesResponse(
    val messages: List<ConversationMessageResponse>,
    @SerialName("has_more") val hasMore: Boolean,
)

@Serializable
internal data class ConversationMessageResponse(
    val id: String,
    val role: String,
    val text: String,
    val passage: ConversationPassageResponse? = null,
    val suggestions: List<String>? = null,
)

@Serializable
internal data class ConversationPassageResponse(
    val quote: String? = null,
)
