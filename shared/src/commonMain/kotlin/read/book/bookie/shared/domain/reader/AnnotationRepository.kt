package read.book.bookie.shared.domain.reader

/**
 * 서버에 남긴 좋아요·메모 (`/v1/books/{book}/annotations`). 문장 단위로만 쓴다.
 * 모든 함수는 실패하면 [read.book.bookie.shared.domain.common.DataError] 를 던진다.
 */
interface AnnotationRepository {
    suspend fun annotations(bookId: String): List<RemoteAnnotation>

    /** 좋아요를 남기고 서버 id 를 돌려준다. 이미 있으면 그 id. */
    suspend fun like(
        bookId: String,
        sentenceId: String,
        text: String,
    ): String

    /** 메모를 남기고 서버 id 를 돌려준다. */
    suspend fun createMemo(
        bookId: String,
        sentenceId: String,
        text: String,
        memo: String,
    ): String

    suspend fun updateMemo(
        id: String,
        memo: String,
    )

    suspend fun delete(id: String)
}

/** 서버의 좋아요 또는 메모 하나. 하이라이트(색만 칠한 것)는 앱에서 쓰지 않아 빼고 준다. */
data class RemoteAnnotation(
    val id: String,
    val sentenceId: String,
    /** 메모면 글, 좋아요면 null */
    val memo: String?,
) {
    val isLike: Boolean get() = memo == null
}
