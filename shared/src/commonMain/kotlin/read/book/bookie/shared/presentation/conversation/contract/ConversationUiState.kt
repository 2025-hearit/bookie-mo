package read.book.bookie.shared.presentation.conversation.contract

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationReadingBook
import read.book.bookie.shared.domain.conversation.ConversationRecommendation

@Stable
internal sealed interface ConversationUiState {
    data object Loading : ConversationUiState

    @Immutable
    data class Success(
        val conversations: ImmutableList<Conversation>,
        val candidates: ImmutableList<ConversationRecommendation> = persistentListOf(),
        val isMutating: Boolean = false,
        val readingBook: ConversationReadingBook? = null,
    ) : ConversationUiState {
        val readingCharacter: ConversationRecommendation?
            get() {
                val book = readingBook ?: return null
                val characters = candidates.filter { it.owned && it.bookId == book.id }
                return characters.firstOrNull { it.characterId == book.id } ?: characters.firstOrNull()
            }

        val recommendation: ConversationRecommendation?
            get() {
                val existingCharacters = conversations.map { it.bookId to it.characterId }.toSet()
                return candidates.firstOrNull { it.owned && (it.bookId to it.characterId) !in existingCharacters }
            }
    }

    data object Error : ConversationUiState
}
