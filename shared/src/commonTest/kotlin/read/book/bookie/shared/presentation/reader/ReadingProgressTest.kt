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
    fun `목차의 장 상태`() {
        assertEquals(ChapterState.Done, chapterState(0, current = 1))
        assertEquals(ChapterState.Current, chapterState(1, current = 1))
        assertEquals(ChapterState.Ahead, chapterState(2, current = 1))
    }
}
