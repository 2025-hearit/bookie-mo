package read.book.bookie.shared.presentation.conversation.contract

internal sealed interface ConversationDetailIntent {
    data object Retry : ConversationDetailIntent

    data object LoadOlderMessages : ConversationDetailIntent
}
