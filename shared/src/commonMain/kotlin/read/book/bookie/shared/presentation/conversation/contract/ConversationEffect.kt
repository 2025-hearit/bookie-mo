package read.book.bookie.shared.presentation.conversation.contract

internal sealed interface ConversationEffect {
    data object CreateFailed : ConversationEffect

    data object DeleteFailed : ConversationEffect

    data class OpenConversation(
        val id: String,
    ) : ConversationEffect
}
