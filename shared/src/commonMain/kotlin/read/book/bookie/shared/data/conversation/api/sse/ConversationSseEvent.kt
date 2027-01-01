package read.book.bookie.shared.data.conversation.api.sse

import read.book.bookie.shared.data.conversation.api.dto.ConversationMessageResponse

internal sealed interface ConversationSseEvent {
    data object Thinking : ConversationSseEvent

    data object Checking : ConversationSseEvent

    data class Message(
        val message: ConversationMessageResponse,
    ) : ConversationSseEvent

    data class Quota(
        val turnsLeft: Int,
    ) : ConversationSseEvent

    data class Error(
        val status: Int,
    ) : ConversationSseEvent

    data object Done : ConversationSseEvent
}
