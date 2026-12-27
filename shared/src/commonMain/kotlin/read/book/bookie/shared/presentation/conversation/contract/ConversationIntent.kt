package read.book.bookie.shared.presentation.conversation.contract

internal sealed interface ConversationIntent {
    data object Retry : ConversationIntent

    data class SelectConversation(
        val id: String,
    ) : ConversationIntent
}
