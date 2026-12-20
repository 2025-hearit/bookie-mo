package read.book.bookie.shared.domain.conversation

internal data class Conversation(
    val id: String,
    val character: ConversationCharacter,
    val name: String,
    val bookTitle: String,
    val excerpt: String,
    val lastActivity: String,
    val unreadCount: Int = 0,
)

internal enum class ConversationCharacter {
    KROMER,
    DEMIAN,
    ELIZABETH,
    GREGOR,
    DARCY,
}
