package read.book.bookie.shared.data.conversation.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ConversationSendBody(
    @SerialName("client_message_id") val clientMessageId: String,
    val text: String,
)
