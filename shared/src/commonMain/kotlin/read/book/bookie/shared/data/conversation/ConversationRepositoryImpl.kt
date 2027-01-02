package read.book.bookie.shared.data.conversation

import com.russhwolf.settings.Settings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import read.book.bookie.shared.data.book.BookApi
import read.book.bookie.shared.data.conversation.api.ConversationApi
import read.book.bookie.shared.data.conversation.api.dto.ConversationMessageResponse
import read.book.bookie.shared.data.conversation.api.dto.ConversationResponse
import read.book.bookie.shared.data.conversation.api.dto.ConversationSendBody
import read.book.bookie.shared.data.conversation.api.dto.CreateConversationBody
import read.book.bookie.shared.data.conversation.api.sse.ConversationSseEvent
import read.book.bookie.shared.data.network.mapDataErrors
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationChapter
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationMessagePage
import read.book.bookie.shared.domain.conversation.ConversationMessagePreview
import read.book.bookie.shared.domain.conversation.ConversationPhase
import read.book.bookie.shared.domain.conversation.ConversationReadingBook
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.domain.conversation.ConversationRepository
import read.book.bookie.shared.domain.conversation.ConversationSceneCard
import read.book.bookie.shared.domain.conversation.ConversationSendEvent

internal class ConversationRepositoryImpl(
    private val api: ConversationApi,
    private val bookApi: BookApi,
    private val settings: Settings,
) : ConversationRepository {
    override suspend fun fetchConversations(book: String?): ImmutableList<Conversation> =
        mapDataErrors {
            api
                .getConversations(book)
                .conversations
                .map { it.toDomain() }
                .toImmutableList()
        }

    override suspend fun fetchRecommendedCharacters(): ImmutableList<ConversationRecommendation> =
        mapDataErrors {
            api
                .getCharacters()
                .characters
                .map {
                    ConversationRecommendation(it.id, it.name, it.book.id, it.book.title, it.portraitUrl, it.color, it.tagline, it.owned)
                }.toImmutableList()
        }

    override suspend fun fetchCurrentReadingBook(): ConversationReadingBook? =
        mapDataErrors {
            bookApi
                .libraryBooks()
                .filter { it.status == "reading" && it.progress?.readAt != null }
                .maxByOrNull { requireNotNull(it.progress?.readAt) }
                ?.let { ConversationReadingBook(it.book, it.author) }
        }

    override suspend fun createConversation(
        bookId: String,
        characterId: String,
    ): Conversation =
        mapDataErrors {
            val created = api.createConversation(CreateConversationBody(bookId, characterId))
            created.greeting?.id?.let { settings.putString(greetingKey(created.conversation.id), it) }
            created.conversation.toDomain()
        }

    override suspend fun deleteConversation(conversationId: String) =
        mapDataErrors {
            api.deleteConversation(conversationId)
            settings.remove(greetingKey(conversationId))
        }

    override suspend fun fetchMessages(
        conversationId: String,
        before: String?,
        limit: Int,
    ): ConversationMessagePage =
        mapDataErrors {
            val response = api.getMessages(conversationId, before, limit)
            ConversationMessagePage(
                messages = response.messages.map { it.toDomain() }.toImmutableList(),
                hasMore = response.hasMore,
            )
        }

    override suspend fun markRead(conversationId: String) = mapDataErrors { api.markRead(conversationId) }

    override fun sendMessage(
        conversationId: String,
        clientMessageId: String,
        text: String,
    ): Flow<ConversationSendEvent> =
        flow {
            mapDataErrors {
                var hasReply = false
                var completed = false
                api
                    .postMessage(conversationId, ConversationSendBody(clientMessageId, text))
                    .collect { event ->
                        when (event) {
                            ConversationSseEvent.Thinking -> {
                                emit(ConversationSendEvent.Phase(ConversationPhase.THINKING))
                            }

                            ConversationSseEvent.Checking -> {
                                emit(ConversationSendEvent.Phase(ConversationPhase.CHECKING))
                            }

                            is ConversationSseEvent.Message -> {
                                val reply = event.message.toDomain()
                                check(!reply.fromUser && reply.replyTo == clientMessageId)
                                hasReply = true
                                emit(ConversationSendEvent.Reply(reply))
                            }

                            is ConversationSseEvent.Quota -> {
                                emit(ConversationSendEvent.Quota(event.turnsLeft))
                            }

                            is ConversationSseEvent.Error -> {
                                throw DataError.Http(event.status)
                            }

                            ConversationSseEvent.Done -> {
                                completed = true
                            }
                        }
                    }
                if (!completed) throw DataError.Network()
                check(hasReply)
            }
        }

    private fun ConversationMessageResponse.toDomain() =
        ConversationMessage(
            id = id,
            text = text,
            fromUser = role.isReaderRole,
            quote = passage?.quote,
            suggestions = suggestions.orEmpty().toImmutableList(),
            clientMessageId = clientMessageId,
            replyTo = replyTo,
            card = card?.let { ConversationSceneCard(it.sceneId, it.text) },
            crisis = crisis == true,
        )

    private fun ConversationResponse.toDomain() =
        Conversation(
            id = id,
            character =
                ConversationCharacter.entries.firstOrNull {
                    it.name.equals(character.id, ignoreCase = true)
                } ?: ConversationCharacter.UNKNOWN,
            name = character.name,
            bookId = book.id,
            bookTitle = book.title,
            lastMessage =
                lastMessage?.let {
                    ConversationMessagePreview(
                        it.text,
                        fromUser = it.role.isReaderRole,
                        at = it.at,
                    )
                },
            updatedAt = updatedAt,
            unreadCount = unreadCount,
            characterId = character.id,
            avatarUrl = character.avatarUrl,
            knowsUntil = knowsUntil?.chapter?.let { ConversationChapter(it, knowsUntil.title) },
            originQuote = origin?.quote?.takeIf { it.isNotBlank() },
            greetingId = settings.getStringOrNull(greetingKey(id)),
        )

    private val String.isReaderRole: Boolean
        get() = this == "user" || this == "reader"

    private fun greetingKey(conversationId: String): String = "conversation.greeting.$conversationId"
}
