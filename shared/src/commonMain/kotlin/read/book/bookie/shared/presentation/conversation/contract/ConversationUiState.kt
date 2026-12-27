package read.book.bookie.shared.presentation.conversation.contract

import kotlinx.collections.immutable.ImmutableList
import read.book.bookie.shared.domain.conversation.Conversation

internal sealed interface ConversationUiState {
    data object Loading : ConversationUiState

    data class Success(
        val conversations: ImmutableList<Conversation>,
    ) : ConversationUiState

    data object Error : ConversationUiState
}
