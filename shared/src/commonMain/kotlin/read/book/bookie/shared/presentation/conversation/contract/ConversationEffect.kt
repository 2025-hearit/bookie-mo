package read.book.bookie.shared.presentation.conversation.contract

internal sealed interface ConversationEffect {
    data class OpenConversation(
        val id: String,
    ) : ConversationEffect
}
