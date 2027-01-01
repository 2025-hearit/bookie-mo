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

/** 한국어 소설을 소리 내지 않고 읽을 때의 대략적인 속도(분당 글자 수) */
internal const val CHARS_PER_MINUTE = 500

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
