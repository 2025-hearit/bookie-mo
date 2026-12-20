package read.book.bookie.shared.domain.book

data class Book(
    val id: String,
    /** 책의 판 */
    val rev: String,
    val title: String,
    val author: String?,
    /** 읽는 순서. 잠긴 장은 없다. */
    val chapters: List<Chapter>,
)

data class Chapter(
    /** 장 번호. 서문은 0 */
    val number: Int,
    val title: String,
    /** 장의 판. 독자 신호를 보낼 때 `seen_rev` 로 쓴다. */
    val rev: String,
    val paragraphs: List<Paragraph>,
)

data class Paragraph(
    /** 예: c1-p003 */
    val id: String,
    val sentences: List<Sentence>,
    /** 제사. 줄바꿈을 살려 보여 준다. */
    val epigraph: Boolean = false,
    /** 이 문단 앞에 장면 구분선이 있다. */
    val sectionBreakBefore: Boolean = false,
)

data class Sentence(
    /** 예: c1-p003-s1 */
    val id: String,
    val text: String,
)

/** 대화할 수 있는 인물 */
data class BookCharacter(
    val id: String,
    val name: String,
    /** 물어본 문장의 장면에 나오는지 */
    val inScene: Boolean,
)
