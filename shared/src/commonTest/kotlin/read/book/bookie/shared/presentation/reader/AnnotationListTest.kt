package read.book.bookie.shared.presentation.reader

import kotlin.test.Test
import kotlin.test.assertEquals

class AnnotationListTest {
    @Test
    fun `내 문장은 책 순서로 보여 주고 좋아요·메모로 거른다`() {
        val notes =
            listOf(
                Annotation("a", "c2-p001", "c2-p001-s1", "셋", memo = "메모"),
                Annotation("b", "c1-p002", "c1-p002-s1", "둘", liked = true),
                Annotation("c", "c1-p001", "c1-p001-s1", "하나", liked = true, memo = "또"),
            )
        assertEquals(listOf("c", "b", "a"), notes.inBookOrder(sampleReaderBook, AnnotationFilter.All).map { it.first.id })
        assertEquals(listOf("c", "b"), notes.inBookOrder(sampleReaderBook, AnnotationFilter.Liked).map { it.first.id })
        assertEquals(listOf("c", "a"), notes.inBookOrder(sampleReaderBook, AnnotationFilter.Memo).map { it.first.id })
    }

    @Test
    fun `같은 문단의 문장은 문장 순서로 놓고 그 문장 시작으로 간다`() {
        val text = "첫 문장. 둘째 문장."
        val p = ReaderBlock.Paragraph("c1-p001", text, listOf(SentenceRange("c1-p001-s1", 0, 5), SentenceRange("c1-p001-s2", 6, text.length)), false)
        val small = ReaderBook("b", "", "", listOf(ReaderChapter(0, 1, "장", listOf(ReaderBlock.Title("장"), p))))
        val notes =
            listOf(
                Annotation("late", "c1-p001", "c1-p001-s2", "둘째 문장.", liked = true),
                Annotation("early", "c1-p001", "c1-p001-s1", "첫 문장.", liked = true),
            )
        val rows = notes.inBookOrder(small, AnnotationFilter.All)
        assertEquals(listOf("early", "late"), rows.map { it.first.id })
        assertEquals(ReadingPosition(0, 1, 6), rows.last().second)
        // 판이 바뀌어 문장이 없어졌으면 문단 처음으로
        assertEquals(ReadingPosition(0), small.positionOfSentence("c1-p001", "c1-p001-s9"))
    }
}
