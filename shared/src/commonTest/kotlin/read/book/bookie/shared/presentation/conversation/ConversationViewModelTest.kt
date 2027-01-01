package read.book.bookie.shared.presentation.conversation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationMessagePreview
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.conversation.ConversationSendEvent
import read.book.bookie.shared.presentation.conversation.contract.ConversationEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `진입 시 전체 목록을 요청하고 실패하면 한 번씩 다시 시도한다`() =
        runTest(dispatcher) {
            var calls = 0
            val repository =
                object : ConversationRepository {
                    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> {
                        assertEquals(null, book)
                        calls++
                        if (calls == 1) throw DataError.Network()
                        return persistentListOf()
                    }

                    override suspend fun fetchMessages(
                        conversationId: String,
                        before: String?,
                        limit: Int,
                    ): ConversationMessagePage = error("Unexpected message request")

                    override suspend fun markRead(conversationId: String): Unit = error("Unexpected read request")

                    override fun sendMessage(
                        conversationId: String,
                        clientMessageId: String,
                        text: String,
                    ): Flow<ConversationSendEvent> = error("Unexpected send request")
                }
            val viewModel = ConversationViewModel(repository)
            assertEquals(ConversationUiState.Loading, viewModel.state.value)
            advanceUntilIdle()
            assertEquals(ConversationUiState.Error, viewModel.state.value)

            viewModel.onIntent(ConversationIntent.Retry)
            viewModel.onIntent(ConversationIntent.Retry)
            assertEquals(ConversationUiState.Loading, viewModel.state.value)
            advanceUntilIdle()
            assertEquals(ConversationUiState.Success(persistentListOf()), viewModel.state.value)
            assertEquals(2, calls)
        }

    @Test
    fun `대화를 열고 전송 완료 후 로딩 화면 없이 목록을 갱신한다`() =
        runTest(dispatcher) {
            val conversation =
                Conversation(
                    id = "conversation-1",
                    character = ConversationCharacter.KROMER,
                    name = "크로머",
                    bookId = "demian",
                    bookTitle = "데미안",
                    lastMessage = null,
                    updatedAt = Instant.fromEpochSeconds(0),
                )
            val conversations = persistentListOf(conversation)
            var nextConversations = conversations
            val repository =
                object : ConversationRepository {
                    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> = nextConversations

                    override suspend fun fetchMessages(
                        conversationId: String,
                        before: String?,
                        limit: Int,
                    ): ConversationMessagePage = error("Unexpected message request")

                    override suspend fun markRead(conversationId: String): Unit = error("Unexpected read request")

                    override fun sendMessage(
                        conversationId: String,
                        clientMessageId: String,
                        text: String,
                    ): Flow<ConversationSendEvent> = error("Unexpected send request")
                }
            val viewModel = ConversationViewModel(repository)
            advanceUntilIdle()

            viewModel.onIntent(ConversationIntent.SelectConversation(conversation.id))

            assertEquals(
                ConversationEffect.OpenConversation(conversation.id),
                viewModel.effects.first(),
            )
            nextConversations =
                persistentListOf(
                    conversation.copy(
                        lastMessage = ConversationMessagePreview("새 답변", fromUser = false),
                        updatedAt = Instant.fromEpochSeconds(1),
                    ),
                )
            viewModel.refreshConversations()
            assertEquals(ConversationUiState.Success(conversations), viewModel.state.value)
            advanceUntilIdle()
            assertEquals(ConversationUiState.Success(nextConversations), viewModel.state.value)
        }
}
