package read.book.bookie.shared.presentation.conversation.contract

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import read.book.bookie.shared.domain.conversation.ConversationMessage

@Stable
internal sealed interface ConversationDetailUiState {
    data object Loading : ConversationDetailUiState

    @Immutable
    data class Success(
        val messages: ImmutableList<ConversationMessage>,
        val olderMessages: OlderMessages,
    ) : ConversationDetailUiState

    data object Error : ConversationDetailUiState
}

internal enum class OlderMessages {
    AVAILABLE,
    LOADING,
    ERROR,
    EXHAUSTED,
}
