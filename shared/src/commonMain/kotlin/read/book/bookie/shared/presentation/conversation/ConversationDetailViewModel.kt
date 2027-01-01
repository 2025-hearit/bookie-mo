package read.book.bookie.shared.presentation.conversation

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.conversation.ConversationSendEvent
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.ConversationSendFailure
import read.book.bookie.shared.presentation.conversation.contract.MAX_MESSAGE_LENGTH
import read.book.bookie.shared.presentation.conversation.contract.OlderMessagesUiState
import read.book.bookie.shared.presentation.conversation.contract.PendingMessageUiState
import kotlin.uuid.Uuid

internal class ConversationDetailViewModel(
    private val conversationId: String,
    private val repository: ConversationRepository,
    private val onConversationChanged: () -> Unit,
) : MviViewModel<ConversationDetailUiState, ConversationDetailIntent, ConversationDetailEffect>(
        ConversationDetailUiState.Loading,
    ) {
    private var editableSend: PendingMessageUiState? = null
    private var markReadJob: Job? = null

    init {
        loadMessages()
    }

    override fun onIntent(intent: ConversationDetailIntent) {
        when (intent) {
            ConversationDetailIntent.Retry -> {
                if (currentState == ConversationDetailUiState.Error) loadMessages()
            }

            ConversationDetailIntent.LoadOlderMessages -> {
                fetchOlderMessages()
            }

            is ConversationDetailIntent.UpdateMessageDraft -> {
                updateSuccess {
                    // 복원한 초안이 제한을 넘으면 내용을 줄이며 편집할 수 있어야 한다.
                    if (intent.text.length <=
                        maxOf(
                            MAX_MESSAGE_LENGTH,
                            draft.length,
                        )
                    ) {
                        copy(draft = intent.text)
                    } else {
                        this
                    }
                }
            }

            ConversationDetailIntent.SendMessage -> {
                sendMessage()
            }

            is ConversationDetailIntent.SendSuggestion -> {
                sendMessage(intent.text)
            }

            ConversationDetailIntent.RetrySend -> {
                retrySend()
            }

            ConversationDetailIntent.ClearFailedSend -> {
                clearFailedSend()
            }
        }
    }

    fun markRead() {
        if (currentState !is ConversationDetailUiState.Success || markReadJob?.isActive == true) return
        markReadJob =
            viewModelScope.launch {
                try {
                    repository.markRead(conversationId)
                } catch (_: DataError) {
                    // 읽음 처리에 실패하면 배지를 유지하고 상세를 다시 열 때 재시도한다.
                    return@launch
                }
                onConversationChanged()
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
        if (state.olderMessages != OlderMessagesUiState.AVAILABLE && state.olderMessages != OlderMessagesUiState.ERROR) return

        val before = state.messages.last().id
        updateSuccess { copy(olderMessages = OlderMessagesUiState.LOADING) }
        viewModelScope.launch {
            try {
                val page = repository.fetchMessages(conversationId, before = before)
                updateSuccess {
                    copy(
                        messages = messages.toPersistentList().addingAll(page.messages),
                        olderMessages = page.olderMessages(),
                    )
                }
            } catch (_: DataError) {
                updateSuccess { copy(olderMessages = OlderMessagesUiState.ERROR) }
            }
        }
    }

    private fun sendMessage(suggestion: String? = null) {
        val state = currentState as? ConversationDetailUiState.Success ?: return
        val message = suggestion ?: state.draft
        if (!state.canSendMessage(message)) return

        val text = message.trim()
        val previousSend = editableSend?.takeIf { it.text == text }
        val clientMessageId = previousSend?.clientMessageId ?: Uuid.random().toString()
        if (suggestion == null || previousSend != null) editableSend = null
        val pending = PendingMessageUiState(clientMessageId, text)
        updateSuccess { copy(draft = if (suggestion == null) "" else draft, pendingSend = pending) }
        send(pending)
    }

    private fun retrySend() {
        val pending = (currentState as? ConversationDetailUiState.Success)?.pendingSend ?: return
        if (pending.failure == null) return

        val retry = pending.copy(phase = null, failure = null)
        updateSuccess { copy(pendingSend = retry) }
        send(retry)
    }

    private fun clearFailedSend() {
        val state = currentState as? ConversationDetailUiState.Success ?: return
        val pending = state.pendingSend ?: return
        if (pending.failure == null) return

        val reply = pending.reply
        if (reply != null) {
            completeSend(pending, reply)
        } else {
            editableSend = pending
            updateSuccess {
                val restoredDraft = if (draft.isBlank()) pending.text else "${pending.text} $draft"
                copy(draft = restoredDraft, pendingSend = null)
            }
        }
    }

    private fun send(pending: PendingMessageUiState) {
        viewModelScope.launch {
            try {
                repository
                    .sendMessage(conversationId, pending.clientMessageId, pending.text)
                    .collect { event ->
                        when (event) {
                            is ConversationSendEvent.Phase -> {
                                updatePending { copy(phase = event.phase) }
                            }

                            is ConversationSendEvent.Reply -> {
                                updatePending {
                                    copy(
                                        phase = null,
                                        reply = event.message,
                                    )
                                }
                            }

                            is ConversationSendEvent.Quota -> {
                                updateSuccess { copy(turnsLeft = event.turnsLeft) }
                            }
                        }
                    }
                val reply =
                    (currentState as? ConversationDetailUiState.Success)?.pendingSend?.reply
                        ?: throw DataError.InvalidData()
                completeSend(pending, reply)
            } catch (error: DataError) {
                updatePending { copy(phase = null, failure = error.toSendFailure()) }
            }
        }
    }

    private fun completeSend(
        pending: PendingMessageUiState,
        reply: ConversationMessage,
    ) {
        updateSuccess {
            val history =
                messages.filterNot {
                    it.id == reply.id || it.replyTo == pending.clientMessageId || it.clientMessageId == pending.clientMessageId
                }
            copy(
                messages = persistentListOf(reply, pending.userMessage).addingAll(history),
                pendingSend = null,
            )
        }
        onConversationChanged()
    }

    private fun updatePending(reduce: PendingMessageUiState.() -> PendingMessageUiState) =
        updateSuccess { copy(pendingSend = pendingSend?.reduce()) }

    private fun updateSuccess(reduce: ConversationDetailUiState.Success.() -> ConversationDetailUiState.Success) =
        setState { (this as? ConversationDetailUiState.Success)?.reduce() ?: this }

    private fun DataError.toSendFailure(): ConversationSendFailure =
        when ((this as? DataError.Http)?.status) {
            402 -> ConversationSendFailure.PURCHASE_REQUIRED
            403 -> ConversationSendFailure.FORBIDDEN
            404 -> ConversationSendFailure.NOT_FOUND
            409 -> ConversationSendFailure.STILL_PROCESSING
            429 -> ConversationSendFailure.NO_TURNS_LEFT
            else -> ConversationSendFailure.OTHER
        }

    private fun ConversationMessagePage.olderMessages(): OlderMessagesUiState =
        if (hasMore && messages.isNotEmpty()) OlderMessagesUiState.AVAILABLE else OlderMessagesUiState.EXHAUSTED
}
