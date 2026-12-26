package read.book.bookie.shared.presentation.conversation

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.launch
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.OlderMessages

internal class ConversationDetailViewModel(
    private val conversationId: String,
    private val repository: ConversationRepository,
) : MviViewModel<ConversationDetailUiState, ConversationDetailIntent, ConversationDetailEffect>(
        ConversationDetailUiState.Loading,
    ) {
    init {
        loadMessages()
    }

    override fun onIntent(intent: ConversationDetailIntent) {
        when (intent) {
            ConversationDetailIntent.Retry -> if (currentState == ConversationDetailUiState.Error) loadMessages()
            ConversationDetailIntent.LoadOlderMessages -> fetchOlderMessages()
        }
    }

    private fun loadMessages() {
        setState { ConversationDetailUiState.Loading }
        viewModelScope.launch {
            val result =
                try {
                    val page = repository.fetchMessages(conversationId)
                    ConversationDetailUiState.Success(page.messages, page.olderMessages())
                } catch (_: DataError) {
                    ConversationDetailUiState.Error
                }
            setState { result }
        }
    }

    private fun fetchOlderMessages() {
        val state = currentState as? ConversationDetailUiState.Success ?: return
        if (state.olderMessages != OlderMessages.AVAILABLE && state.olderMessages != OlderMessages.ERROR) return

        setState { state.copy(olderMessages = OlderMessages.LOADING) }
        viewModelScope.launch {
            val result =
                try {
                    val page =
                        repository.fetchMessages(conversationId, before = state.messages.last().id)
                    state.copy(
                        messages = state.messages.toPersistentList().addingAll(page.messages),
                        olderMessages = page.olderMessages(),
                    )
                } catch (_: DataError) {
                    state.copy(olderMessages = OlderMessages.ERROR)
                }
            setState { result }
        }
    }

    private fun ConversationMessagePage.olderMessages(): OlderMessages =
        if (hasMore && messages.isNotEmpty()) OlderMessages.AVAILABLE else OlderMessages.EXHAUSTED
}
