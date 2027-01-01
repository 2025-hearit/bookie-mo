package read.book.bookie.shared.presentation.conversation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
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
    private var fetchJob: Job? = null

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

    fun refreshConversations() {
        fetchData(keepCurrentList = true)
    }

    private fun fetchData(keepCurrentList: Boolean = false) {
        fetchJob?.cancel()
        if (!keepCurrentList) setState { ConversationUiState.Loading }
        fetchJob =
            viewModelScope.launch {
                val result =
                    try {
                        ConversationUiState.Success(repository.fetchConversations())
                    } catch (_: DataError) {
                        if (keepCurrentList) return@launch
                        ConversationUiState.Error
                    }
                setState { result }
            }
    }
}
