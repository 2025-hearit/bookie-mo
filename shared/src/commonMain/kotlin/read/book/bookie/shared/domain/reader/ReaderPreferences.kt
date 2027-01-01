package read.book.bookie.shared.domain.reader

/** 이 기기의 보기 설정, 읽던 위치, 책갈피, 좋아요·메모 */
interface ReaderPreferences {
    fun loadSettings(): ReaderSettings

    fun saveSettings(value: ReaderSettings)

    fun loadPosition(bookId: String): SavedPosition?

    fun savePosition(
        bookId: String,
        value: SavedPosition,
    )

    /** 책갈피. 꽂은 순서대로 둔다. */
    fun loadBookmarks(bookId: String): List<SavedPosition>

    fun saveBookmarks(
        bookId: String,
        value: List<SavedPosition>,
    )

    /** 좋아요·메모. 만든 순서대로 둔다. */
    fun loadAnnotations(bookId: String): List<SavedAnnotation>

    fun saveAnnotations(
        bookId: String,
        value: List<SavedAnnotation>,
    )
}

/** 문장 하나에 남긴 좋아요·메모. [text] 는 남길 때의 문장 글이라 판이 바뀌어도 보여 줄 수 있다. */
data class SavedAnnotation(
    val id: String,
    val paragraphId: String,
    val sentenceId: String,
    val text: String,
    val liked: Boolean,
    val memo: String?,
)

/** 리더 보기 설정 (글자 크기, 줄 간격, 테마, 넘김 방식). */
data class ReaderSettings(
    val dark: Boolean = true,
    val fontScale: Float = 1.0f,
    /** 줄 간격이 정해지지 않은 블록(본문)에 쓰는 줄 간격 배수 */
    val lineHeight: Float = 1.9f,
    val scroll: Boolean = false,
)

/** 읽던 위치. 판이 바뀌어도 찾을 수 있게 문단 id 로 저장한다. [offset] 은 문단 안 글자 위치. */
data class SavedPosition(
    val paragraphId: String,
    val offset: Int,
)
