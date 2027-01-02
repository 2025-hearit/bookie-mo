package read.book.bookie.shared.presentation.conversation

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState

internal class ConversationViewModel(
    private val repository: ConversationRepository,
) : MviViewModel<ConversationUiState, ConversationIntent, ConversationEffect>(ConversationUiState.Loading) {
    private var fetchJob: Job? = null
    private var refreshPending = false

    init {
        fetchData()
    }

    override fun onIntent(intent: ConversationIntent) {
        val list = currentState as? ConversationUiState.Success
        when (intent) {
            ConversationIntent.Retry -> {
                if (currentState == ConversationUiState.Error) fetchData()
            }

            is ConversationIntent.SelectConversation -> {
                if (list?.conversations?.any { it.id == intent.id } == true) {
                    sendEffect(ConversationEffect.OpenConversation(intent.id))
                }
            }

            ConversationIntent.StartRecommendedConversation -> {
                list?.recommendation?.let(::startConversation)
            }

            is ConversationIntent.StartConversationWith -> {
                if (list == null || list.conversations.isNotEmpty()) return
                list.candidates
                    .firstOrNull {
                        it.owned && it.bookId == intent.bookId && it.characterId == intent.characterId
                    }?.let(::startConversation)
            }

            is ConversationIntent.DeleteConversation -> {
                if (list == null || list.conversations.none { it.id == intent.id }) return
                mutateList(ConversationEffect.DeleteFailed) {
                    repository.deleteConversation(intent.id)
                    updateList {
                        copy(
                            conversations =
                                conversations
                                    .filterNot { it.id == intent.id }
                                    .toImmutableList(),
                        )
                    }
                    if (list.conversations.size == 1) refreshPending = true
                }
            }
        }
    }

    fun refreshConversations() {
        if ((currentState as? ConversationUiState.Success)?.isMutating == true) {
            refreshPending = true
        } else {
            fetchData(keepCurrentList = true)
        }
    }

    private fun fetchData(keepCurrentList: Boolean = false) {
        fetchJob?.cancel()
        if (!keepCurrentList) setState { ConversationUiState.Loading }
        fetchJob =
            viewModelScope.launch {
                val recommendations =
                    async {
                        try {
                            repository.fetchRecommendedCharacters()
                        } catch (_: DataError) {
                            null
                        }
                    }
                val conversations =
                    try {
                        repository.fetchConversations()
                    } catch (_: DataError) {
                        recommendations.cancel()
                        if (currentState !is ConversationUiState.Success) setState { ConversationUiState.Error }
                        return@launch
                    }
                if (conversations.isNotEmpty()) {
                    setState {
                        (this as? ConversationUiState.Success)?.copy(conversations = conversations)
                            ?: ConversationUiState.Success(conversations)
                    }
                }
                val readingBook =
                    if (conversations.isEmpty()) {
                        try {
                            repository.fetchCurrentReadingBook()
                        } catch (_: DataError) {
                            null
                        }
                    } else {
                        null
                    }
                val candidates = recommendations.await()
                setState {
                    val previous = this as? ConversationUiState.Success ?: ConversationUiState.Success(conversations)
                    if (conversations.isEmpty() && candidates == null && previous.candidates.isEmpty()) {
                        ConversationUiState.Error
                    } else {
                        previous.copy(
                            conversations = conversations,
                            candidates = candidates ?: previous.candidates,
                            readingBook = readingBook,
                        )
                    }
                }
            }
    }

    private fun startConversation(candidate: ConversationRecommendation) {
        mutateList(ConversationEffect.CreateFailed) {
            val created = repository.createConversation(candidate.bookId, candidate.characterId)
            updateList {
                val updated = listOf(created) + conversations.filterNot { it.id == created.id }
                copy(conversations = updated.toImmutableList())
            }
            sendEffect(ConversationEffect.OpenConversation(created.id))
        }
    }

    private fun mutateList(
        failure: ConversationEffect,
        action: suspend () -> Unit,
    ) {
        val list = currentState as? ConversationUiState.Success ?: return
        if (list.isMutating) return
        // 생성·삭제보다 먼저 시작한 조회 결과로 목록을 덮어쓰지 않도록 취소한다.
        refreshPending = fetchJob?.isActive == true
        fetchJob?.cancel()
        updateList { copy(isMutating = true) }
        viewModelScope.launch {
            try {
                action()
            } catch (_: DataError) {
                sendEffect(failure)
            } finally {
                updateList { copy(isMutating = false) }
                if (refreshPending) {
                    refreshPending = false
                    if (isActive) refreshConversations()
                }
            }
        }
    }

    private fun updateList(update: ConversationUiState.Success.() -> ConversationUiState.Success) {
        setState { (this as? ConversationUiState.Success)?.update() ?: this }
    }
}
