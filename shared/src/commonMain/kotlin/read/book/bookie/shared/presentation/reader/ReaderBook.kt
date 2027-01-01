package read.book.bookie.shared.presentation.reader

import read.book.bookie.shared.domain.book.Book
import read.book.bookie.shared.domain.book.Chapter
import read.book.bookie.shared.domain.book.Paragraph

/** 리더가 그리는 책. [Book] 을 화면에 쌓이는 블록으로 펼친 것. */
data class ReaderBook(
    val id: String,
    val title: String,
    val author: String,
    val chapters: List<ReaderChapter>,
) {
    /** 내 문장 목록처럼 문단을 여러 번 찾을 때 책 전체를 다시 훑지 않게 한 번만 만든다. */
    private val paragraphs: Map<String, ReaderBlock.Paragraph> by lazy {
        chapters.flatMap { it.blocks }.filterIsInstance<ReaderBlock.Paragraph>().associateBy { it.paragraphId }
    }

    /** [fromSentenceId] 부터 문단 끝까지의 문장들. 줄바꿈과 이어진 공백은 한 칸으로 줄인다. 없는 문장이면 빈 목록. */
    fun sentencesOf(
        paragraphId: String,
        fromSentenceId: String,
    ): List<String> {
        val paragraph = paragraph(paragraphId) ?: return emptyList()
        return paragraph.sentences
            .dropWhile { it.id != fromSentenceId }
            .map { paragraph.text.substring(it.start, it.end).trim().replace(WHITESPACE, " ") }
            .filter { it.isNotEmpty() }
    }

    /** 문단 id → 화면 위치. 다른 판에서 없어진 문단이면 같은 장에서 그 앞의 가장 가까운 문단, 장도 없으면 책 처음. */
    fun positionOf(paragraphId: String, offset: Int = 0): ReadingPosition {
        val number = chapterNumberOf(paragraphId) ?: return ReadingPosition()
        val chapter = chapters.firstOrNull { it.number == number } ?: return ReadingPosition()
        val paragraphs = chapter.blocks.withIndex().filter { it.value is ReaderBlock.Paragraph }
        val exact = paragraphs.firstOrNull { it.value.paragraphId == paragraphId }
        if (exact != null) {
            // 장의 첫 문단 처음이면 장 제목부터 보여 준다.
            val atChapterStart = exact.index == paragraphs.first().index && offset == 0
            return if (atChapterStart) {
                ReadingPosition(chapter.index)
            } else {
                ReadingPosition(chapter.index, exact.index, offset)
            }
        }
        val order = paragraphOrderOf(paragraphId)
        val before = paragraphs.lastOrNull { paragraphOrderOf(it.value.paragraphId.orEmpty()) < order }
        return ReadingPosition(chapter.index, before?.index ?: 0)
    }

    /** 문장이 시작하는 화면 위치. 문장이 없어졌으면 그 문단 처음. */
    fun positionOfSentence(paragraphId: String, sentenceId: String): ReadingPosition {
        val start = paragraph(paragraphId)?.sentences?.firstOrNull { it.id == sentenceId }?.start ?: 0
        return positionOf(paragraphId, start)
    }

    fun paragraph(paragraphId: String): ReaderBlock.Paragraph? = paragraphs[paragraphId]

    /** 화면 위치 → 문단 id. 장 제목·구분선이면 바로 뒤 문단. */
    fun paragraphIdAt(position: ReadingPosition): String? =
        chapters.getOrNull(position.chapter)?.blocks?.drop(position.block)?.firstNotNullOfOrNull { it.paragraphId }
}

data class ReaderChapter(
    /** 책 안의 순서 (0부터) */
    val index: Int,
    /** 장 번호. 서문은 0 */
    val number: Int,
    val title: String,
    val blocks: List<ReaderBlock>,
)

/** 화면에 위에서 아래로 쌓이는 블록 하나. */
sealed interface ReaderBlock {
    val text: String
    val style: BlockStyle
    val paragraphId: String? get() = null

    /** 장 번호 ("1장") */
    data class Label(override val text: String) : ReaderBlock {
        override val style = BlockStyle.Label
    }

    /** 장 제목 */
    data class Title(override val text: String) : ReaderBlock {
        override val style = BlockStyle.Title
    }

    /** 장면 구분선 */
    data object SectionBreak : ReaderBlock {
        override val text = "* * *"
        override val style = BlockStyle.SectionBreak
    }

    data class Paragraph(
        override val paragraphId: String,
        override val text: String,
        val sentences: List<SentenceRange>,
        val epigraph: Boolean,
    ) : ReaderBlock {
        override val style = if (epigraph) BlockStyle.Epigraph else BlockStyle.Body
    }
}

/** [ReaderBlock.Paragraph.text] 안에서 문장이 차지하는 글자 범위 */
data class SentenceRange(val id: String, val start: Int, val end: Int)

/** 블록 레이아웃. 길이는 모두 본문 글자 크기 기준 em. */
data class BlockStyle(
    val fontSizeEm: Float = 1f,
    val medium: Boolean = false,
    val centered: Boolean = false,
    val letterSpacingEm: Float = 0f,
    /** null 이면 보기 설정의 줄 간격 */
    val lineHeight: Float? = null,
    val opacity: Float = 1f,
    val marginTop: Float = 0f,
    val marginBottom: Float = 0f,
    val marginHorizontal: Float = 0f,
) {
    companion object {
        val Label = BlockStyle(
            fontSizeEm = 0.75f,
            centered = true,
            letterSpacingEm = 0.1f,
            opacity = 0.5f,
            marginTop = 0.4f,
            marginBottom = 1.1f,
        )
        val Title = BlockStyle(
            fontSizeEm = 1.4f,
            medium = true,
            centered = true,
            lineHeight = 1.4f,
            marginBottom = 1.8f,
        )
        val Body = BlockStyle(marginTop = 1f, marginBottom = 1f)
        val Epigraph = BlockStyle(
            fontSizeEm = 0.94f,
            opacity = 0.75f,
            marginTop = 1f,
            marginBottom = 2f,
            marginHorizontal = 1.5f,
        )
        val SectionBreak = BlockStyle(
            centered = true,
            opacity = 0.5f,
            marginTop = 1.6f,
            marginBottom = 1.6f,
        )
    }
}

internal fun Book.toReaderBook() =
    ReaderBook(
        id = id,
        title = title,
        author = author.orEmpty(),
        chapters = chapters.mapIndexed { index, chapter -> chapter.toReaderChapter(index) },
    )

private fun Chapter.toReaderChapter(index: Int) =
    ReaderChapter(
        index = index,
        number = number,
        title = title,
        blocks =
            buildList {
                if (number > 0) add(ReaderBlock.Label("${number}장"))
                add(ReaderBlock.Title(title))
                paragraphs.forEach { paragraph ->
                    if (paragraph.sectionBreakBefore) add(ReaderBlock.SectionBreak)
                    add(paragraph.toBlock())
                }
            },
    )

private fun Paragraph.toBlock(): ReaderBlock.Paragraph {
    val text = StringBuilder()
    val ranges =
        sentences.map { sentence ->
            // 본문은 문장 안의 줄바꿈을 공백으로 잇고, 제사는 줄바꿈을 살린다.
            val content = if (epigraph) sentence.text else sentence.text.replace('\n', ' ')
            if (text.isNotEmpty() && !text.last().isWhitespace()) text.append(' ')
            val start = text.length
            text.append(content)
            SentenceRange(sentence.id, start, text.length)
        }
    return ReaderBlock.Paragraph(paragraphId = id, text = text.toString(), sentences = ranges, epigraph = epigraph)
}

private val WHITESPACE = Regex("""\s+""")
private val PARAGRAPH_ID = Regex("""c(\d+)-p(\d+)""")

/** "c1-p003" → 1 */
internal fun chapterNumberOf(paragraphId: String): Int? =
    PARAGRAPH_ID.matchEntire(paragraphId)?.groupValues?.get(1)?.toIntOrNull()

/** "c1-p003" → 3 */
internal fun paragraphOrderOf(paragraphId: String): Int =
    PARAGRAPH_ID.matchEntire(paragraphId)?.groupValues?.get(2)?.toIntOrNull() ?: 0

/** 책갈피가 가리키는 문단 앞부분. 책갈피 목록에 보여 준다. */
fun ReaderBook.excerptAt(
    paragraphId: String,
    offset: Int,
    maxLength: Int = 60,
): String? {
    val paragraph =
        chapters.asSequence().flatMap { it.blocks }.filterIsInstance<ReaderBlock.Paragraph>()
            .firstOrNull { it.paragraphId == paragraphId } ?: return null
    val text = paragraph.text.substring(offset.coerceIn(0, paragraph.text.length)).replace('\n', ' ').trim()
    return if (text.length > maxLength) text.take(maxLength) + "…" else text
}
