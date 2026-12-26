package read.book.bookie.shared.data.conversation.api.dto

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
    @SerialName("client_message_id") val clientMessageId: String? = null,
    @SerialName("reply_to") val replyTo: String? = null,
    val card: ConversationSceneCardResponse? = null,
    val crisis: Boolean? = null,
)

@Serializable
internal data class ConversationPassageResponse(
    val quote: String? = null,
)

@Serializable
internal data class ConversationSceneCardResponse(
    @SerialName("scene_id") val sceneId: String,
    val text: String,
)
