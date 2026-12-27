package read.book.bookie.shared.data.conversation.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
internal data class ConversationResponse(
    val id: String,
    val book: ConversationBookResponse,
    val character: ConversationCharacterResponse,
    @SerialName("last_message") val lastMessage: LastMessageResponse? = null,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("updated_at") val updatedAt: Instant,
)
