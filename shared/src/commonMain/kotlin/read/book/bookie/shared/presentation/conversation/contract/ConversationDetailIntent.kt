package read.book.bookie.shared.presentation.conversation.contract

internal sealed interface ConversationDetailIntent {
    data object Retry : ConversationDetailIntent

    data object LoadOlderMessages : ConversationDetailIntent

    data class UpdateMessageDraft(
        val text: String,
    ) : ConversationDetailIntent

    data object SendMessage : ConversationDetailIntent

    data class SendSuggestion(
        val text: String,
    ) : ConversationDetailIntent

    data object RetrySend : ConversationDetailIntent

    data object ClearFailedSend : ConversationDetailIntent
}
