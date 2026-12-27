package read.book.bookie.shared.presentation.conversation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState

internal class ConversationViewModel(
    private val repository: ConversationRepository,
) : MviViewModel<ConversationUiState, ConversationIntent, ConversationEffect>(ConversationUiState.Loading) {
    init {
        fetchData()
    }

    override fun onIntent(intent: ConversationIntent) {
        when (intent) {
            ConversationIntent.Retry -> {
                if (currentState == ConversationUiState.Error) fetchData()
            }

            is ConversationIntent.SelectConversation -> {
                val state = currentState as? ConversationUiState.Success ?: return
                if (state.conversations.any { it.id == intent.id }) {
                    sendEffect(ConversationEffect.OpenConversation(intent.id))
                }
            }
        }
    }

    private fun fetchData() {
        setState { ConversationUiState.Loading }
        viewModelScope.launch {
            val result =
                try {
                    ConversationUiState.Success(repository.fetchConversations())
                } catch (_: DataError) {
                    ConversationUiState.Error
                }
            setState { result }
        }
    }
}
