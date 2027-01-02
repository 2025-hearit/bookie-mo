package read.book.bookie.shared.domain.conversation

import androidx.compose.runtime.Immutable
import kotlin.time.Instant

@Immutable
internal data class Conversation(
    val id: String,
    val character: ConversationCharacter,
    val name: String,
    val bookId: String,
    val bookTitle: String,
    val lastMessage: ConversationMessagePreview?,
    val updatedAt: Instant,
    val unreadCount: Int = 0,
    val characterId: String = character.name.lowercase(),
    val avatarUrl: String? = null,
    val knowsUntil: ConversationChapter? = null,
    val originQuote: String? = null,
    val greetingId: String? = null,
)

@Immutable
internal data class ConversationChapter(
    val number: Int,
    val title: String?,
)

@Immutable
internal data class ConversationMessagePreview(
    val text: String,
    val fromUser: Boolean,
    val at: Instant? = null,
)

@Immutable
internal data class ConversationRecommendation(
    val characterId: String,
    val name: String,
    val bookId: String,
    val bookTitle: String,
    val portraitUrl: String?,
    val color: String?,
    val tagline: String? = null,
    val owned: Boolean = true,
)

@Immutable
internal data class ConversationReadingBook(
    val id: String,
    val author: String?,
)

internal enum class ConversationCharacter(
    val displayName: String,
) {
    KROMER("크로머"),
    DEMIAN("데미안"),
    ELIZABETH("엘리자베스"),
    GREGOR("그레고르"),
    DARCY("다아시"),
    UNKNOWN(""),
}
