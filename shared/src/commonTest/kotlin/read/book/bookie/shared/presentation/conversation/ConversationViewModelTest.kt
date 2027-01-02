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
import read.book.bookie.shared.domain.conversation.ConversationReadingBook
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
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
                object : ListRepository() {
                    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> {
                        assertEquals(null, book)
                        calls++
                        if (calls == 1) throw DataError.Network()
                        return persistentListOf()
                    }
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
    fun `빈 대화 목록에서 인물 조회가 실패하면 재시도할 수 있다`() =
        runTest(dispatcher) {
            val candidate = ConversationRecommendation("demian", "데미안", "demian", "데미안", null, null)
            var failRecommendation = true
            val repository =
                object : ListRepository() {
                    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> = persistentListOf()

                    override suspend fun fetchRecommendedCharacters(): ImmutableList<ConversationRecommendation> {
                        if (failRecommendation) throw DataError.Network()
                        return persistentListOf(candidate)
                    }
                }
            val viewModel = ConversationViewModel(repository)
            advanceUntilIdle()
            assertEquals(ConversationUiState.Error, viewModel.state.value)

            failRecommendation = false
            viewModel.onIntent(ConversationIntent.Retry)
            advanceUntilIdle()
            val state = viewModel.state.value as ConversationUiState.Success
            assertEquals(candidate, state.recommendation)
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
                object : ListRepository() {
                    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> = nextConversations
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

    @Test
    fun `대화 중인 인물은 추천에서 제외하고 생성과 삭제 성공을 목록에 반영한다`() =
        runTest(dispatcher) {
            val existing = ConversationRecommendation("kromer", "크로머", "demian", "데미안", null, null)
            val candidate =
                ConversationRecommendation("creature", "피조물", "frankenstein", "프랑켄슈타인", null, null)
            val conversation =
                Conversation(
                    id = "existing",
                    character = ConversationCharacter.KROMER,
                    name = existing.name,
                    bookId = existing.bookId,
                    bookTitle = existing.bookTitle,
                    lastMessage = null,
                    updatedAt = Instant.fromEpochSeconds(0),
                    characterId = existing.characterId,
                )
            val created =
                conversation.copy(
                    id = "created",
                    character = ConversationCharacter.UNKNOWN,
                    name = candidate.name,
                    bookId = candidate.bookId,
                    bookTitle = candidate.bookTitle,
                    characterId = candidate.characterId,
                )
            var creates = 0
            var failDelete = true
            val repository =
                object : ListRepository() {
                    override suspend fun fetchConversations(book: String?) = persistentListOf(conversation)

                    override suspend fun fetchRecommendedCharacters() = persistentListOf(existing, candidate)

                    override suspend fun createConversation(
                        bookId: String,
                        characterId: String,
                    ): Conversation {
                        creates++
                        assertEquals(candidate.bookId, bookId)
                        assertEquals(candidate.characterId, characterId)
                        return created
                    }

                    override suspend fun deleteConversation(conversationId: String) {
                        assertEquals(created.id, conversationId)
                        if (failDelete) throw DataError.Network()
                    }
                }
            val viewModel = ConversationViewModel(repository)
            advanceUntilIdle()

            fun list() = viewModel.state.value as ConversationUiState.Success

            assertEquals(candidate, list().recommendation)
            viewModel.onIntent(ConversationIntent.StartRecommendedConversation)
            viewModel.onIntent(ConversationIntent.StartRecommendedConversation)
            advanceUntilIdle()
            assertEquals(1, creates)
            assertEquals(ConversationEffect.OpenConversation(created.id), viewModel.effects.first())
            assertEquals(listOf(created, conversation), list().conversations)
            assertEquals(null, list().recommendation)

            viewModel.onIntent(ConversationIntent.DeleteConversation(created.id))
            advanceUntilIdle()
            assertEquals(ConversationEffect.DeleteFailed, viewModel.effects.first())
            assertEquals(listOf(created, conversation), list().conversations)

            failDelete = false
            viewModel.onIntent(ConversationIntent.DeleteConversation(created.id))
            advanceUntilIdle()
            assertEquals(listOf(conversation), list().conversations)
            assertEquals(candidate, list().recommendation)
        }

    @Test
    fun `대화가 없으면 읽는 책 대표 인물을 찾고 선택한 다른 인물과 대화를 시작한다`() =
        runTest(dispatcher) {
            val other = ConversationRecommendation("elizabeth", "엘리자베스", "pride", "오만과 편견", null, null)
            val supporting = ConversationRecommendation("kromer", "크로머", "demian", "데미안", null, null)
            val hero = supporting.copy(characterId = "demian", name = "데미안")
            val created =
                Conversation(
                    id = "new",
                    character = ConversationCharacter.ELIZABETH,
                    name = other.name,
                    bookId = other.bookId,
                    bookTitle = other.bookTitle,
                    lastMessage = null,
                    updatedAt = Instant.fromEpochSeconds(0),
                )
            val repository =
                object : ListRepository() {
                    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> = persistentListOf()

                    override suspend fun fetchRecommendedCharacters(): ImmutableList<ConversationRecommendation> =
                        persistentListOf(other, supporting, hero)

                    override suspend fun fetchCurrentReadingBook(): ConversationReadingBook = ConversationReadingBook("demian", "헤르만 헤세")

                    override suspend fun createConversation(
                        bookId: String,
                        characterId: String,
                    ): Conversation {
                        assertEquals(other.bookId, bookId)
                        assertEquals(other.characterId, characterId)
                        return created
                    }
                }
            val viewModel = ConversationViewModel(repository)
            advanceUntilIdle()

            assertEquals(hero, (viewModel.state.value as ConversationUiState.Success).readingCharacter)
            viewModel.onIntent(ConversationIntent.StartConversationWith(other.bookId, other.characterId))
            advanceUntilIdle()
            assertEquals(ConversationEffect.OpenConversation(created.id), viewModel.effects.first())
        }

    private abstract class ListRepository : ConversationRepository {
        override suspend fun fetchRecommendedCharacters(): ImmutableList<ConversationRecommendation> = persistentListOf()

        override suspend fun fetchCurrentReadingBook(): ConversationReadingBook? = null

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
        ): ConversationMessagePage = error("Unexpected message request")

        override suspend fun markRead(conversationId: String): Unit = error("Unexpected read request")

        override fun sendMessage(
            conversationId: String,
            clientMessageId: String,
            text: String,
        ): Flow<ConversationSendEvent> = error("Unexpected send request")
    }
}
