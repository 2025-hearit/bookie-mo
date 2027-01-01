package read.book.bookie.shared.presentation.reader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BookSearchTest {
    private val book = sampleReaderBook

    @Test
    fun `검색은 대소문자를 가리지 않고 위치와 문맥을 준다`() {
        val hits = book.search(" demian ")
        assertEquals(1, hits.size)
        val hit = hits.single()
        assertEquals(ReadingPosition(chapter = 1, block = 3, offset = 991), hit.position)
        assertEquals("Demian", hit.snippet.substring(hit.matchStart, hit.matchEnd))
        assertTrue(hit.snippet.startsWith("…"))
        assertTrue('\n' !in hit.snippet)
    }

    @Test
    fun `한글 검색어도 찾고 빈 검색어는 결과가 없다`() {
        assertEquals("c1-p002", book.search("데미안").single().paragraphId)
        assertTrue(book.search("   ").isEmpty())
    }

    @Test
    fun `검색 결과는 최대 개수까지만 준다`() {
        assertEquals(MAX_SEARCH_HITS, book.search("가").size)
    }
}
