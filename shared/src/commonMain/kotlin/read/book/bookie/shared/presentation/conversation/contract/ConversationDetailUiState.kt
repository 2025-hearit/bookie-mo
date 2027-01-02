package read.book.bookie.shared.presentation.conversation.contract

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationPhase

internal const val MAX_MESSAGE_LENGTH = 400

@Stable
internal sealed interface ConversationDetailUiState {
    data object Loading : ConversationDetailUiState

    @Immutable
    data class Success(
        val messages: ImmutableList<ConversationMessage>,
        val olderMessages: OlderMessagesUiState,
        val draft: String = "",
        val pendingSend: PendingMessageUiState? = null,
        val turnsLeft: Int? = null,
    ) : ConversationDetailUiState {
        val canSend: Boolean
            get() = canSendMessage(draft)

        fun canSendMessage(text: String): Boolean =
            text.isNotBlank() && text.length <= MAX_MESSAGE_LENGTH && pendingSend == null && turnsLeft != 0

        fun isFirstChat(firstGreetingId: String?): Boolean {
            if (pendingSend != null) return false
            if (messages.isEmpty()) return true
            val greeting = messages.singleOrNull() ?: return false
            return olderMessages == OlderMessagesUiState.EXHAUSTED && !greeting.fromUser && greeting.id == firstGreetingId
        }
    }

    data object Error : ConversationDetailUiState
}

internal enum class OlderMessagesUiState {
    AVAILABLE,
    LOADING,
    ERROR,
    EXHAUSTED,
}

@Immutable
internal data class PendingMessageUiState(
    val clientMessageId: String,
    val text: String,
    val phase: ConversationPhase? = null,
    val reply: ConversationMessage? = null,
    val failure: ConversationSendFailure? = null,
) {
    val userMessage: ConversationMessage
        get() =
            ConversationMessage(
                id = "client:$clientMessageId",
                text = text,
                fromUser = true,
                clientMessageId = clientMessageId,
            )
}

internal enum class ConversationSendFailure {
    PURCHASE_REQUIRED,
    FORBIDDEN,
    NOT_FOUND,
    STILL_PROCESSING,
    NO_TURNS_LEFT,
    OTHER,
}
