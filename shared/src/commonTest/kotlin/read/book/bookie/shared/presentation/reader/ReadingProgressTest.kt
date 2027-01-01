package read.book.bookie.shared.presentation.reader

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingProgressTest {
    private val book = sampleReaderBook

    @Test
    fun `책 처음이면 0퍼센트이고 이 장을 다 읽는 시간이 남는다`() {
        assertEquals(ReadingProgress(chapter = 0, percent = 0, chapterMinutesLeft = 2), book.progressAt(ReadingPosition()))
    }

    @Test
    fun `문단 중간 위치까지 센다`() {
        // 1장 600 + 둘째 문단 400 = 1000자 / 전체 2000자
        val progress = book.progressAt(ReadingPosition(chapter = 1, block = 3, offset = 500))
        assertEquals(1, progress.chapter)
        assertEquals(75, progress.percent)
        assertEquals(1, progress.chapterMinutesLeft)
    }

    @Test
    fun `장 끝이면 남은 시간이 0분이다`() {
        val progress = book.progressAt(ReadingPosition(chapter = 0, block = 3, offset = 400))
        assertEquals(50, progress.percent)
        assertEquals(0, progress.chapterMinutesLeft)
    }

    @Test
    fun `글자 범위를 넘는 오프셋은 문단 끝으로 본다`() {
        assertEquals(30, book.progressAt(ReadingPosition(chapter = 0, block = 2, offset = 9_999)).percent)
    }

    @Test
    fun `진행 바의 비율로 위치를 찾으면 그 위치의 진행률도 같은 비율이다`() {
        assertEquals(ReadingPosition(), book.positionAtFraction(0f))
        // 전체 2000자 중 700자째: 1장 둘째 문단 100번째 글자
        assertEquals(ReadingPosition(0, 3, 100), book.positionAtFraction(0.35f))
        // 2장 첫 문단 처음이면 장 제목부터 보여 준다
        assertEquals(ReadingPosition(1), book.positionAtFraction(0.5f))
        // 끝이면 마지막 글자
        assertEquals(ReadingPosition(1, 3, 999), book.positionAtFraction(1f))
        for (percent in listOf(10, 35, 62, 99)) {
            assertEquals(percent, book.progressAt(book.positionAtFraction(percent / 100f)).percent)
        }
    }

    @Test
    fun `목차의 장 상태`() {
        assertEquals(ChapterState.Done, chapterState(0, current = 1))
        assertEquals(ChapterState.Current, chapterState(1, current = 1))
        assertEquals(ChapterState.Ahead, chapterState(2, current = 1))
    }
}
