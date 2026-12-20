package read.book.bookie.shared.data.conversation

import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

internal object SampleConversationRepository : ConversationRepository {
    override suspend fun fetchConversations(): ImmutableList<Conversation> =
        persistentListOf(
            Conversation(
                id = "sample-1",
                character = ConversationCharacter.KROMER,
                name = "크로머",
                bookTitle = "데미안",
                excerpt = "“그럼 증명해 봐. 내일 그 집 앞에서.”",
                lastActivity = "2분 전",
                unreadCount = 2,
            ),
            Conversation(
                id = "sample-2",
                character = ConversationCharacter.DEMIAN,
                name = "데미안",
                bookTitle = "데미안",
                excerpt = "“두려움을 이용하는 사람은…”",
                lastActivity = "1시간 전",
            ),
            Conversation(
                id = "sample-3",
                character = ConversationCharacter.ELIZABETH,
                name = "엘리자베스",
                bookTitle = "오만과 편견",
                excerpt = "“첫인상이 다 틀린 건 아니잖아요?”",
                lastActivity = "어제",
            ),
            Conversation(
                id = "sample-4",
                character = ConversationCharacter.GREGOR,
                name = "그레고르",
                bookTitle = "변신",
                excerpt = "“가족들이 문 앞에서 웅성거려.”",
                lastActivity = "3일 전",
            ),
            Conversation(
                id = "sample-5",
                character = ConversationCharacter.DARCY,
                name = "다아시",
                bookTitle = "오만과 편견",
                excerpt = "“그날 무도회에서 나는…”",
                lastActivity = "지난주",
            ),
        )
}
