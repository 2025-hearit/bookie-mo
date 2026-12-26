package read.book.bookie.shared.presentation.conversation

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.launch
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.conversation.ConversationSendEvent
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.ConversationSendFailure
import read.book.bookie.shared.presentation.conversation.contract.OlderMessagesUiState
import read.book.bookie.shared.presentation.conversation.contract.PendingMessageUiState
import kotlin.uuid.Uuid

private const val MAX_MESSAGE_LENGTH = 400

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
            ConversationDetailIntent.Retry -> {
                if (currentState == ConversationDetailUiState.Error) loadMessages()
            }

            ConversationDetailIntent.LoadOlderMessages -> {
                fetchOlderMessages()
            }

            is ConversationDetailIntent.UpdateMessageDraft -> {
                if (intent.text.length <= MAX_MESSAGE_LENGTH) updateSuccess { copy(draft = intent.text) }
            }

            ConversationDetailIntent.SendMessage -> {
                sendMessage()
            }

            ConversationDetailIntent.RetrySend -> {
                retrySend()
            }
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

    private fun sendMessage() {
        val state = currentState as? ConversationDetailUiState.Success ?: return
        if (!state.canSend) return

        val pending = PendingMessageUiState(Uuid.random().toString(), state.draft.trim())
        updateSuccess { copy(draft = "", pendingSend = pending) }
        send(pending)
    }

    private fun retrySend() {
        val pending = (currentState as? ConversationDetailUiState.Success)?.pendingSend ?: return
        if (pending.failure == null) return

        val retry = pending.copy(phase = null, failure = null)
        updateSuccess { copy(pendingSend = retry) }
        send(retry)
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
                updateSuccess {
                    val reply = pendingSend?.reply ?: return@updateSuccess this
                    val history =
                        messages.filterNot {
                            it.id == reply.id || it.replyTo == pending.clientMessageId || it.clientMessageId == pending.clientMessageId
                        }
                    copy(
                        messages = persistentListOf(reply, pending.userMessage).addingAll(history),
                        pendingSend = null,
                    )
                }
            } catch (error: DataError) {
                updatePending { copy(phase = null, failure = error.toSendFailure()) }
            }
        }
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
