package read.book.bookie.shared.presentation.reader

import kotlin.math.ceil

/** 하단 바에 보여 줄 읽기 진행률 */
data class ReadingProgress(
    val chapter: Int,
    /** 책 전체에서 지금 위치까지 읽은 비율 (0~100, 내림) */
    val percent: Int,
    /** 이 장을 끝내는 데 남은 시간(분, 올림). 장 끝이면 0 */
    val chapterMinutesLeft: Int,
)

/** 책 안 검색 결과 하나. [snippet] 안에서 찾은 글자는 [matchStart] 부터 [matchEnd] 전까지다. */
data class SearchHit(
    val position: ReadingPosition,
    val paragraphId: String,
    val snippet: String,
    val matchStart: Int,
    val matchEnd: Int,
)

/** 한국어 소설을 소리 내지 않고 읽을 때의 대략적인 속도(분당 글자 수) */
internal const val CHARS_PER_MINUTE = 500

/** 검색 결과를 이 개수까지만 보여 준다. 흔한 글자 하나로 찾아도 목록이 끝없이 길어지지 않게. */
internal const val MAX_SEARCH_HITS = 200

/** 결과 문맥에서 찾은 글자 앞뒤로 보여 줄 글자 수 */
private const val SNIPPET_CONTEXT = 24

/** 본문 문단만 센다. 장 번호·제목·구분선은 읽는 양에 넣지 않는다. */
private fun ReaderBlock.readableLength(): Int = if (this is ReaderBlock.Paragraph) text.length else 0

private fun ReaderChapter.length(): Int = blocks.sumOf { it.readableLength() }

/** [position] 앞에 있는 장 안의 본문 글자 수 */
private fun ReaderChapter.readBefore(position: ReadingPosition): Int {
    val before = blocks.take(position.block).sumOf { it.readableLength() }
    val inBlock = blocks.getOrNull(position.block)?.readableLength()?.let { position.offset.coerceIn(0, it) } ?: 0
    return before + inBlock
}

fun ReaderBook.progressAt(position: ReadingPosition): ReadingProgress {
    val chapterIndex = position.chapter.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
    val chapter = chapters.getOrNull(chapterIndex) ?: return ReadingProgress(0, 0, 0)
    val total = chapters.sumOf { it.length() }
    val readInChapter = chapter.readBefore(position)
    val read = chapters.take(chapterIndex).sumOf { it.length() } + readInChapter
    val percent = if (total == 0) 0 else (read * 100L / total).toInt()
    val left = chapter.length() - readInChapter
    return ReadingProgress(
        chapter = chapterIndex,
        percent = percent,
        chapterMinutesLeft = ceil(left.toDouble() / CHARS_PER_MINUTE).toInt(),
    )
}

/**
 * 책 전체에서 [fraction](0~1) 만큼 읽은 곳. 진행 바를 끌어 옮길 때 쓴다.
 * 본문 글자 수로 나누므로 [progressAt] 과 짝이 맞는다.
 */
fun ReaderBook.positionAtFraction(fraction: Float): ReadingPosition {
    val total = chapters.sumOf { it.length() }
    if (total == 0) return ReadingPosition()
    var left = (fraction.coerceIn(0f, 1f) * total).toInt().coerceAtMost(total - 1)
    for (chapter in chapters) {
        chapter.blocks.forEach { block ->
            val length = block.readableLength()
            if (left < length) return positionOf(block.paragraphId ?: return@forEach, left)
            left -= length
        }
    }
    return ReadingPosition()
}

/** 본문 문단에서 [query] 를 찾는다. 대소문자는 가리지 않는다. 앞뒤 공백만 있거나 비어 있으면 결과가 없다. */
fun ReaderBook.search(query: String): List<SearchHit> {
    val needle = query.trim()
    if (needle.isEmpty()) return emptyList()
    val hits = mutableListOf<SearchHit>()
    for (chapter in chapters) {
        chapter.blocks.forEachIndexed { blockIndex, block ->
            if (block !is ReaderBlock.Paragraph) return@forEachIndexed
            var from = 0
            while (hits.size < MAX_SEARCH_HITS) {
                val at = block.text.indexOf(needle, from, ignoreCase = true)
                if (at < 0) break
                hits += block.hitAt(ReadingPosition(chapter.index, blockIndex, at), at, needle.length)
                from = at + needle.length
            }
            if (hits.size >= MAX_SEARCH_HITS) return hits
        }
    }
    return hits
}

private fun ReaderBlock.Paragraph.hitAt(
    position: ReadingPosition,
    at: Int,
    length: Int,
): SearchHit {
    val start = (at - SNIPPET_CONTEXT).coerceAtLeast(0)
    val end = (at + length + SNIPPET_CONTEXT).coerceAtMost(text.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < text.length) "…" else ""
    // 줄바꿈은 결과 한 줄에 담기 위해 공백으로 바꾼다. 글자 수가 같아서 위치는 그대로다.
    val body = text.substring(start, end).replace('\n', ' ')
    val matchStart = prefix.length + (at - start)
    return SearchHit(
        position = position,
        paragraphId = paragraphId,
        snippet = prefix + body + suffix,
        matchStart = matchStart,
        matchEnd = matchStart + length,
    )
}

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

/** [start] 부터 [end] 전까지(마지막 페이지면 [end] 가 null) 안에 있는 위치인지 */
fun ReadingPosition.isWithin(
    start: ReadingPosition,
    end: ReadingPosition?,
): Boolean = this >= start && (end == null || this < end)

/** 「내 문장」 목록의 필터 */
enum class AnnotationFilter { All, Liked, Memo }

/** 「내 문장」 목록: [filter] 에 맞는 것만 책 순서로, 각자의 위치와 함께. */
fun List<Annotation>.inBookOrder(
    book: ReaderBook,
    filter: AnnotationFilter,
): List<Pair<Annotation, ReadingPosition>> =
    filter {
        when (filter) {
            AnnotationFilter.All -> true
            AnnotationFilter.Liked -> it.liked
            AnnotationFilter.Memo -> !it.memo.isNullOrBlank()
        }
    }.map { it to book.positionOfSentence(it.paragraphId, it.sentenceId) }
        .sortedBy { it.second }

/** 목차에서 장의 상태: 지나온 장, 읽는 중인 장, 아직 안 읽은 장 */
enum class ChapterState { Done, Current, Ahead }

fun chapterState(
    chapter: Int,
    current: Int,
): ChapterState =
    when {
        chapter < current -> ChapterState.Done
        chapter == current -> ChapterState.Current
        else -> ChapterState.Ahead
    }
