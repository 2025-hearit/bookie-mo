package read.book.bookie.shared.data.conversation.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
internal data class ConversationListResponse(
    val conversations: List<ConversationResponse>,
)

@Serializable
internal data class ConversationResponse(
    val id: String,
    val book: ConversationBookResponse,
    val character: ConversationCharacterResponse,
    @SerialName("last_message") val lastMessage: LastMessageResponse? = null,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("updated_at") val updatedAt: Instant,
    @SerialName("knows_until") val knowsUntil: ConversationChapterResponse? = null,
    val origin: ConversationOriginResponse? = null,
)

@Serializable
internal data class ConversationChapterResponse(
    val chapter: Int? = null,
    val title: String? = null,
)

@Serializable
internal data class ConversationOriginResponse(
    val quote: String? = null,
)

@Serializable
internal data class ConversationBookResponse(
    val id: String,
    val title: String,
)

@Serializable
internal data class ConversationCharacterResponse(
    val id: String,
    val name: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
internal data class LastMessageResponse(
    val role: String,
    val text: String,
    val at: Instant? = null,
)
