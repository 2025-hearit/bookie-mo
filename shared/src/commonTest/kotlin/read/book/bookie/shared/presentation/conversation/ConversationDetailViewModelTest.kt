package read.book.bookie.shared.presentation.conversation

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationPhase
import read.book.bookie.shared.domain.conversation.ConversationReadingBook
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.conversation.ConversationSendEvent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.ConversationSendFailure
import read.book.bookie.shared.presentation.conversation.contract.OlderMessagesUiState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `자동 인사말만 있는 방에서 첫 대화를 시작하면 초안과 인사말을 유지한다`() =
        runTest(dispatcher) {
            val greeting = ConversationMessage("greeting", "나를 만나러 왔구나.", fromUser = false)
            val finishSend = CompletableDeferred<Unit>()
            val sentMessages = mutableListOf<String>()
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(persistentListOf(greeting), hasMore = false) },
                    onSend = { id, text ->
                        flow {
                            sentMessages += text
                            finishSend.await()
                            emit(ConversationSendEvent.Reply(ConversationMessage("reply", "안녕", false, replyTo = id)))
                        }
                    },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) {}
            advanceUntilIdle()

            assertTrue(viewModel.success().isFirstChat(greeting.id))
            assertFalse(viewModel.success().isFirstChat(null))
            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft("쓰던 메시지"))
            viewModel.onIntent(ConversationDetailIntent.SendSuggestion("안녕, 넌 누구야?"))
            viewModel.onIntent(ConversationDetailIntent.SendSuggestion("여기서 뭐 하고 있어?"))
            advanceUntilIdle()

            assertEquals(listOf("안녕, 넌 누구야?"), sentMessages)
            assertEquals("안녕, 넌 누구야?", viewModel.success().pendingSend?.text)
            assertEquals("쓰던 메시지", viewModel.success().draft)
            assertFalse(viewModel.success().isFirstChat(greeting.id))

            finishSend.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf("안녕", "안녕, 넌 누구야?", greeting.text), viewModel.success().messages.map { it.text })
            assertEquals("쓰던 메시지", viewModel.success().draft)
        }

    @Test
    fun `선택한 대화의 첫 페이지를 요청하고 실패 시 다시 시도한다`() =
        runTest(dispatcher) {
            val repository =
                MessagesRepository(
                    { throw DataError.Network() },
                    { ConversationMessagePage(persistentListOf(), hasMore = false) },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) {}
            assertEquals(ConversationDetailUiState.Loading, viewModel.state.value)
            advanceUntilIdle()
            assertEquals(ConversationDetailUiState.Error, viewModel.state.value)

            viewModel.onIntent(ConversationDetailIntent.Retry)
            viewModel.onIntent(ConversationDetailIntent.Retry)
            advanceUntilIdle()

            assertEquals(
                ConversationDetailUiState.Success(
                    persistentListOf(),
                    OlderMessagesUiState.EXHAUSTED,
                ),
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
            val viewModel = ConversationDetailViewModel("selected", repository) {}
            advanceUntilIdle()
            assertEquals(
                ConversationDetailUiState.Success(
                    firstPage,
                    OlderMessagesUiState.AVAILABLE,
                ),
                viewModel.state.value,
            )

            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            assertEquals(
                ConversationDetailUiState.Success(firstPage, OlderMessagesUiState.LOADING),
                viewModel.state.value,
            )
            advanceUntilIdle()
            assertEquals(
                ConversationDetailUiState.Success(firstPage, OlderMessagesUiState.ERROR),
                viewModel.state.value,
            )

            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            advanceUntilIdle()
            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            advanceUntilIdle()
            assertEquals(
                ConversationDetailUiState.Success(
                    firstPage.adding(older),
                    OlderMessagesUiState.EXHAUSTED,
                ),
                viewModel.state.value,
            )
            assertEquals(listOf(null, "m2", "m2"), repository.cursors)
        }

    @Test
    fun `부분 응답 후 연결이 끊기면 같은 ID와 본문으로 재시도하고 말풍선을 중복 표시하지 않는다`() =
        runTest(dispatcher) {
            var completedSends = 0
            val attempts = mutableListOf<Pair<String, String>>()
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(persistentListOf(), hasMore = false) },
                    onSend = { clientMessageId, text ->
                        flow {
                            attempts += clientMessageId to text
                            emit(ConversationSendEvent.Phase(ConversationPhase.THINKING))
                            emit(
                                ConversationSendEvent.Reply(
                                    ConversationMessage(
                                        "reply",
                                        "잘 들었어요",
                                        false,
                                        replyTo = clientMessageId,
                                    ),
                                ),
                            )
                            if (attempts.size == 1) throw DataError.Network()
                            emit(ConversationSendEvent.Quota(12))
                        }
                    },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) { completedSends++ }
            advanceUntilIdle()

            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft("  안녕하세요  "))
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            advanceUntilIdle()

            assertEquals(0, completedSends)
            val failed = assertNotNull(viewModel.success().pendingSend)
            assertEquals(ConversationSendFailure.OTHER, failed.failure)
            assertEquals("reply", failed.reply?.id)
            assertTrue(failed.clientMessageId.matches(Regex("[A-Za-z0-9_-]{8,64}")))
            assertEquals(listOf(failed.clientMessageId to "안녕하세요"), attempts)

            viewModel.onIntent(ConversationDetailIntent.RetrySend)
            viewModel.onIntent(ConversationDetailIntent.RetrySend)
            advanceUntilIdle()

            assertEquals(listOf(attempts.first(), attempts.first()), attempts)
            assertEquals(listOf("잘 들었어요", "안녕하세요"), viewModel.success().messages.map { it.text })
            assertEquals(12, viewModel.success().turnsLeft)
            assertEquals(1, completedSends)
            assertNull(viewModel.success().pendingSend)
        }

    @Test
    fun `전송 실패를 닫은 뒤 원문을 보내면 ID를 유지하고 수정하면 새 ID를 발급한다`() =
        runTest(dispatcher) {
            val attempts = mutableListOf<Pair<String, String>>()
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(persistentListOf(), hasMore = false) },
                    onSend = { id, text ->
                        flow {
                            attempts += id to text
                            if (attempts.size < 3) throw DataError.Http(403)
                            emit(
                                ConversationSendEvent.Reply(
                                    ConversationMessage(
                                        "reply",
                                        "답",
                                        false,
                                        replyTo = id,
                                    ),
                                ),
                            )
                        }
                    },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) {}
            advanceUntilIdle()

            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft("첫 질문"))
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            advanceUntilIdle()
            assertEquals(
                ConversationSendFailure.FORBIDDEN,
                viewModel.success().pendingSend?.failure,
            )

            viewModel.onIntent(ConversationDetailIntent.ClearFailedSend)
            assertEquals("첫 질문", viewModel.success().draft)
            assertNull(viewModel.success().pendingSend)
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            advanceUntilIdle()
            assertEquals(attempts.first(), attempts[1])

            viewModel.onIntent(ConversationDetailIntent.ClearFailedSend)
            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft("수정한 질문"))
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            advanceUntilIdle()

            assertEquals(listOf("첫 질문", "첫 질문", "수정한 질문"), attempts.map { it.second })
            assertEquals(2, attempts.map { it.first }.distinct().size)
            assertEquals(listOf("답", "수정한 질문"), viewModel.success().messages.map { it.text })
        }

    @Test
    fun `실패를 닫으면 입력 중인 글과 실패한 원문을 모두 복원한다`() =
        runTest(dispatcher) {
            val finishSend = CompletableDeferred<Unit>()
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(persistentListOf(), hasMore = false) },
                    onSend = { _, _ ->
                        flow {
                            finishSend.await()
                            throw DataError.Network()
                        }
                    },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) {}
            advanceUntilIdle()
            val original = "가".repeat(240)
            val nextDraft = "나".repeat(200)
            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft(original))
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft(nextDraft))
            finishSend.complete(Unit)
            advanceUntilIdle()

            viewModel.onIntent(ConversationDetailIntent.ClearFailedSend)
            assertEquals("$original $nextDraft", viewModel.success().draft)
            assertNull(viewModel.success().pendingSend)
            assertFalse(viewModel.success().canSend)

            viewModel.onIntent(
                ConversationDetailIntent.UpdateMessageDraft(
                    viewModel.success().draft.dropLast(
                        1,
                    ),
                ),
            )
            assertEquals(440, viewModel.success().draft.length)
            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft(nextDraft))
            assertTrue(viewModel.success().canSend)
        }

    @Test
    fun `읽음 요청이 성공한 뒤에만 목록 갱신을 요청한다`() =
        runTest(dispatcher) {
            val finishRead = CompletableDeferred<Unit>()
            var reads = 0
            var refreshes = 0
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(persistentListOf(), hasMore = false) },
                    onRead = {
                        reads++
                        if (reads == 1) throw DataError.Network()
                        finishRead.await()
                    },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) { refreshes++ }
            advanceUntilIdle()
            viewModel.markRead()
            advanceUntilIdle()
            assertEquals(0, refreshes)
            viewModel.markRead()
            viewModel.markRead()
            advanceUntilIdle()
            assertEquals(2, reads)
            assertEquals(0, refreshes)
            finishRead.complete(Unit)
            advanceUntilIdle()
            assertEquals(1, refreshes)
        }

    @Test
    fun `이전 페이지 응답이 전송 완료 뒤에 와도 새 메시지를 유지한다`() =
        runTest(dispatcher) {
            val older = CompletableDeferred<ConversationMessagePage>()
            val recent = ConversationMessage("recent", "최근", fromUser = false)
            val repository =
                MessagesRepository(
                    { ConversationMessagePage(persistentListOf(recent), hasMore = true) },
                    { older.await() },
                    onSend = {
                        id,
                        _,
                        ->
                        flow {
                            emit(
                                ConversationSendEvent.Reply(
                                    ConversationMessage(
                                        "reply",
                                        "답",
                                        false,
                                        replyTo = id,
                                    ),
                                ),
                            )
                        }
                    },
                )
            val viewModel = ConversationDetailViewModel("selected", repository) {}
            advanceUntilIdle()

            viewModel.onIntent(ConversationDetailIntent.LoadOlderMessages)
            viewModel.onIntent(ConversationDetailIntent.UpdateMessageDraft("질문"))
            viewModel.onIntent(ConversationDetailIntent.SendMessage)
            advanceUntilIdle()
            assertEquals(OlderMessagesUiState.LOADING, viewModel.success().olderMessages)

            older.complete(
                ConversationMessagePage(
                    persistentListOf(
                        ConversationMessage(
                            "older",
                            "이전",
                            true,
                        ),
                    ),
                    hasMore = false,
                ),
            )
            advanceUntilIdle()

            assertEquals(
                listOf("답", "질문", "최근", "이전"),
                viewModel.success().messages.map { it.text },
            )
            assertEquals(OlderMessagesUiState.EXHAUSTED, viewModel.success().olderMessages)
        }

    private fun ConversationDetailViewModel.success(): ConversationDetailUiState.Success = state.value as ConversationDetailUiState.Success

    private class MessagesRepository(
        vararg results: suspend () -> ConversationMessagePage,
        private val onSend: (String, String) -> Flow<ConversationSendEvent> = { _, _ -> error("Unexpected send request") },
        private val onRead: suspend () -> Unit = { error("Unexpected read request") },
    ) : ConversationRepository {
        override suspend fun fetchCurrentReadingBook(): ConversationReadingBook? = null

        private val pages = results.iterator()
        val cursors = mutableListOf<String?>()

        override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> = error("Unexpected conversation list request")

        override suspend fun markRead(conversationId: String) {
            assertEquals("selected", conversationId)
            onRead()
        }

        override suspend fun fetchRecommendedCharacters() = persistentListOf<ConversationRecommendation>()

        override suspend fun createConversation(
            bookId: String,
            characterId: String,
        ): Conversation = error("Unexpected conversation creation")

        override suspend fun deleteConversation(conversationId: String) {
            error("Unexpected conversation deletion")
        }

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

        override fun sendMessage(
            conversationId: String,
            clientMessageId: String,
            text: String,
        ): Flow<ConversationSendEvent> {
            assertEquals("selected", conversationId)
            return onSend(clientMessageId, text)
        }
    }
}
