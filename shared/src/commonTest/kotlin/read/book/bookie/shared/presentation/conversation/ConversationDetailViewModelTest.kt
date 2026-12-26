package read.book.bookie.shared.presentation.conversation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.OlderMessages
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `선택한 대화의 첫 페이지를 요청하고 실패 시 다시 시도한다`() =
        runTest(dispatcher) {
            val repository =
                MessagesRepository(
                    { throw DataError.Network() },
                    { ConversationMessagePage(persistentListOf(), hasMore = false) },
                )
            val viewModel = ConversationDetailViewModel("selected", repository)
            assertEquals(ConversationDetailUiState.Loading, viewModel.state.value)
            advanceUntilIdle()
            assertEquals(ConversationDetailUiState.Error, viewModel.state.value)

            viewModel.onIntent(ConversationDetailIntent.Retry)
            viewModel.onIntent(ConversationDetailIntent.Retry)
            advanceUntilIdle()

            assertEquals(
                ConversationDetailUiState.Success(persistentListOf(), OlderMessages.EXHAUSTED),
                viewModel.state.value,
            )
            assertEquals(listOf<String?>(null, null), repository.cursors)
        }

    @Test
    fun `이전 페이지 실패 시 메시지를 유지하고 같은 커서로 재시도한다`() =
        runTest(dispatcher) {
            val recent = ConversationMessage("m3", "최근 메시지", fromUser = true)
            val oldestOnFirstPage = ConversationMessage("m2", "첫 페이지의 마지막 메시지", fromUser = false)
            val older = ConversationMessage("m1", "이전 메시지", fromUser = true)
            val firstPage = persistentListOf(recent, oldestOnFirstPage)
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(firstPage, hasMore = true) },
                    { throw DataError.Network() },
                    { ConversationMessagePage(persistentListOf(older), hasMore = false) },
                )
            val viewModel = ConversationDetailViewModel("selected", repository)
            advanceUntilIdle()
            assertEquals(ConversationDetailUiState.Success(firstPage, OlderMessages.AVAILABLE), viewModel.state.value)

            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            assertEquals(ConversationDetailUiState.Success(firstPage, OlderMessages.LOADING), viewModel.state.value)
            advanceUntilIdle()
            assertEquals(ConversationDetailUiState.Success(firstPage, OlderMessages.ERROR), viewModel.state.value)

            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            advanceUntilIdle()
            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            advanceUntilIdle()
            assertEquals(
                ConversationDetailUiState.Success(firstPage.adding(older), OlderMessages.EXHAUSTED),
                viewModel.state.value,
            )
            assertEquals(listOf(null, "m2", "m2"), repository.cursors)
        }

    private class MessagesRepository(
        vararg results: () -> ConversationMessagePage,
    ) : ConversationRepository {
        private val pages = results.iterator()
        val cursors = mutableListOf<String?>()

        override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> = error("Unexpected conversation list request")

        override suspend fun fetchMessages(
            conversationId: String,
            before: String?,
            limit: Int,
        ): ConversationMessagePage {
            assertEquals("selected", conversationId)
            assertEquals(30, limit)
            cursors += before
            return pages.next()()
        }
    }
}
