package read.book.bookie.shared.domain.conversation

internal sealed interface ConversationSendEvent {
    data class Phase(
        val phase: ConversationPhase,
    ) : ConversationSendEvent

    data class Reply(
        val message: ConversationMessage,
    ) : ConversationSendEvent

    data class Quota(
        val turnsLeft: Int,
    ) : ConversationSendEvent
}

internal enum class ConversationPhase {
    THINKING,
    CHECKING,
}
