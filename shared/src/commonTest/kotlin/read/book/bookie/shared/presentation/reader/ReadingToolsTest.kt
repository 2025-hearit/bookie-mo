package read.book.bookie.shared.presentation.reader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReadingToolsTest {
    private fun paragraph(
        id: String,
        text: String,
    ) = ReaderBlock.Paragraph(id, text, listOf(SentenceRange("$id-s1", 0, text.length)), epigraph = false)

    // 1장: 본문 600자 + 400자, 2장: 본문 1000자. 장 번호·제목은 읽는 양에 넣지 않는다.
    private val book =
        ReaderBook(
            id = "tale",
            title = "이야기",
            author = "",
            chapters =
                listOf(
                    ReaderChapter(
                        0,
                        1,
                        "첫 장",
                        listOf(
                            ReaderBlock.Label("1장"),
                            ReaderBlock.Title("첫 장"),
                            paragraph("c1-p001", "가".repeat(600)),
                            paragraph("c1-p002", "나".repeat(392) + "데미안을 만났다"),
                        ),
                    ),
                    ReaderChapter(
                        1,
                        2,
                        "둘째 장",
                        listOf(
                            ReaderBlock.Label("2장"),
                            ReaderBlock.Title("둘째 장"),
                            ReaderBlock.SectionBreak,
                            paragraph("c2-p001", "다".repeat(991) + "Demian\n이다"),
                        ),
                    ),
                ),
        )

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

    @Test
    fun `책갈피 문맥은 오프셋부터 자른다`() {
        assertEquals("데미안을 만났다", book.excerptAt("c1-p002", 392))
        assertEquals("가".repeat(60) + "…", book.excerptAt("c1-p001", 0))
        assertNull(book.excerptAt("없는-문단", 0))
    }

    @Test
    fun `위치가 범위 안인지 본다`() {
        val start = ReadingPosition(0, 2, 0)
        val end = ReadingPosition(0, 3, 0)
        assertTrue(ReadingPosition(0, 2, 100).isWithin(start, end))
        assertTrue(!end.isWithin(start, end))
        assertTrue(ReadingPosition(1, 0, 0).isWithin(start, null))
    }

    @Test
    fun `내 문장은 책 순서로 보여 주고 좋아요·메모로 거른다`() {
        val notes =
            listOf(
                Annotation("a", "c2-p001", "셋", memo = "메모"),
                Annotation("b", "c1-p002", "둘", liked = true),
                Annotation("c", "c1-p001", "하나", liked = true, memo = "또"),
            )
        assertEquals(listOf("c", "b", "a"), notes.inBookOrder(book, AnnotationFilter.All).map { it.first.id })
        assertEquals(listOf("c", "b"), notes.inBookOrder(book, AnnotationFilter.Liked).map { it.first.id })
        assertEquals(listOf("c", "a"), notes.inBookOrder(book, AnnotationFilter.Memo).map { it.first.id })
    }

    @Test
    fun `목차의 장 상태`() {
        assertEquals(ChapterState.Done, chapterState(0, current = 1))
        assertEquals(ChapterState.Current, chapterState(1, current = 1))
        assertEquals(ChapterState.Ahead, chapterState(2, current = 1))
    }
}
