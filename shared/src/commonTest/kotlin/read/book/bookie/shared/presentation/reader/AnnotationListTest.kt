package read.book.bookie.shared.presentation.reader

import kotlin.test.Test
import kotlin.test.assertEquals

class AnnotationListTest {
    @Test
    fun `내 문장은 책 순서로 보여 주고 좋아요·메모로 거른다`() {
        val notes =
            listOf(
                Annotation("a", "c2-p001", "셋", memo = "메모"),
                Annotation("b", "c1-p002", "둘", liked = true),
                Annotation("c", "c1-p001", "하나", liked = true, memo = "또"),
            )
        assertEquals(listOf("c", "b", "a"), notes.inBookOrder(sampleReaderBook, AnnotationFilter.All).map { it.first.id })
        assertEquals(listOf("c", "b"), notes.inBookOrder(sampleReaderBook, AnnotationFilter.Liked).map { it.first.id })
        assertEquals(listOf("c", "a"), notes.inBookOrder(sampleReaderBook, AnnotationFilter.Memo).map { it.first.id })
    }
}
