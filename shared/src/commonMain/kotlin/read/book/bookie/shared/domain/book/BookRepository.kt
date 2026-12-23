package read.book.bookie.shared.domain.book

/** 모든 함수는 실패하면 [read.book.bookie.shared.domain.common.DataError] 를 던진다. */
interface BookRepository {
    /** 지금 판의 책. 서버에 닿지 않으면 저장해 둔 책을 준다. */
    suspend fun openBook(bookId: String): Book

    /** 이어서 읽을 문단 id. 읽은 기록이 없으면 null */
    suspend fun currentParagraph(bookId: String): String?

    /** [current] 를 이어서 읽을 곳으로, [furthest] 까지 읽은 것으로 저장한다. 가장 멀리 읽은 곳은 줄지 않는다. */
    suspend fun saveProgress(
        bookId: String,
        current: String,
        furthest: String,
    )

    /** [sentenceId] 의 장면 기준으로 대화할 수 있는 인물. 장면에 나오는 인물이 앞에 온다. */
    suspend fun characters(
        bookId: String,
        sentenceId: String,
    ): List<BookCharacter>
}
