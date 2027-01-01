package read.book.bookie.shared.presentation.reader

import read.book.bookie.shared.domain.book.Book
import read.book.bookie.shared.domain.book.Chapter
import read.book.bookie.shared.domain.book.Paragraph
import read.book.bookie.shared.domain.book.Sentence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.assertNull

class ReaderBookTest {
    private fun paragraph(
        id: String,
        vararg sentences: String,
        epigraph: Boolean = false,
        breakBefore: Boolean = false,
    ) = Paragraph(id, sentences.mapIndexed { i, text -> Sentence("$id-s${i + 1}", text) }, epigraph, breakBefore)

    private val book =
        Book(
            id = "tale",
            rev = "r",
            title = "이야기",
            author = null,
            chapters =
                listOf(
                    Chapter(0, "서문", "r0", listOf(paragraph("c0-p001", "첫 줄\n둘째 줄", epigraph = true))),
                    Chapter(
                        1,
                        "첫 장",
                        "r1",
                        listOf(
                            paragraph("c1-p001", "하나.", "둘\n이다."),
                            paragraph("c1-p002", "셋."),
                            paragraph("c1-p004", "넷.", breakBefore = true),
                        ),
                    ),
                ),
        ).toReaderBook()

    @Test
    fun `서문에는 장 번호가 없고 제사는 줄바꿈을 살린다`() {
        val blocks = book.chapters[0].blocks
        assertIs<ReaderBlock.Title>(blocks[0])
        assertEquals("첫 줄\n둘째 줄", blocks[1].text)
    }

    @Test
    fun `문장을 이어 붙이고 문장 범위를 남긴다`() {
        val paragraph = assertIs<ReaderBlock.Paragraph>(book.chapters[1].blocks[2])
        assertEquals("하나. 둘 이다.", paragraph.text)
        assertEquals(
            listOf("c1-p001-s1" to "하나.", "c1-p001-s2" to "둘 이다."),
            paragraph.sentences.map { it.id to paragraph.text.substring(it.start, it.end) },
        )
    }

    @Test
    fun `장면 구분선은 문단 앞에 들어간다`() {
        val blocks = book.chapters[1].blocks
        assertEquals("1장", assertIs<ReaderBlock.Label>(blocks[0]).text)
        assertEquals(ReaderBlock.SectionBreak, blocks[4])
        assertEquals("c1-p004", blocks[5].paragraphId)
    }

    @Test
    fun `문단 id로 읽던 위치를 되찾는다`() {
        assertEquals(ReadingPosition(1, 3, 1), book.positionOf("c1-p002", 1))
        assertEquals("c1-p002", book.paragraphIdAt(ReadingPosition(1, 3, 1)))
        assertEquals(ReadingPosition(1), book.positionOf("c1-p001"), "장 첫 문단이면 제목부터")
        assertEquals("c1-p004", book.paragraphIdAt(ReadingPosition(1, 4)), "구분선이면 뒤 문단")
    }

    @Test
    fun `없어진 문단이면 가까운 앞 문단이나 책 처음으로 간다`() {
        assertEquals(ReadingPosition(1, 3), book.positionOf("c1-p003", 5))
        assertEquals(ReadingPosition(), book.positionOf("c9-p001"))
        assertEquals(ReadingPosition(), book.positionOf("이상한 값"))
    }

    @Test
    fun `책갈피 문맥은 오프셋부터 자른다`() {
        assertEquals("데미안을 만났다", sampleReaderBook.excerptAt("c1-p002", 392))
        assertEquals("가".repeat(60) + "…", sampleReaderBook.excerptAt("c1-p001", 0))
        assertNull(sampleReaderBook.excerptAt("없는-문단", 0))
    }

    @Test
    fun `위치가 범위 안인지 본다`() {
        val start = ReadingPosition(0, 2, 0)
        val end = ReadingPosition(0, 3, 0)
        assertTrue(ReadingPosition(0, 2, 100).isWithin(start, end))
        assertTrue(!end.isWithin(start, end))
        assertTrue(ReadingPosition(1, 0, 0).isWithin(start, null))
    }
}
