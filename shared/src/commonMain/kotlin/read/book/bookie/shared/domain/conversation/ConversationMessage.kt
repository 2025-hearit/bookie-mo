package read.book.bookie.shared.domain.conversation

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
internal data class ConversationMessage(
    val id: String,
    val text: String,
    val fromUser: Boolean,
    val quote: String? = null,
    val suggestions: ImmutableList<String> = persistentListOf(),
)

@Immutable
internal data class ConversationMessagePage(
    val messages: ImmutableList<ConversationMessage>,
    val hasMore: Boolean,
)
