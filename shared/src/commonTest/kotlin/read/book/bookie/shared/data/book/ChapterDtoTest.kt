package read.book.bookie.shared.data.book

import read.book.bookie.shared.data.network.BookieJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ChapterDtoTest {
    private val json =
        """
        {"schema":"chapter/v1","book":"tale","chapter":0,"title":"서문","rev":"000000000000","새필드":{"a":1},
         "paragraphs":[
           {"id":"c0-p001","kind":"epigraph","sentences":[{"id":"c0-p001-s1","ko":"첫 줄\n둘째 줄","status":"ai","alts":[],"notes":[]}]},
           {"id":"c0-p002","section_break_before":true,"sentences":[{"id":"c0-p002-s1","ko":"본문.","status":"ai","alts":[],"notes":[]}]}]}
        """.trimIndent()

    @Test
    fun `장 파일을 읽고 모르는 필드는 무시한다`() {
        val chapter = BookieJson.decodeFromString<ChapterDto>(json).toDomain()
        val (epigraph, body) = chapter.paragraphs
        assertTrue(epigraph.epigraph && !epigraph.sectionBreakBefore)
        assertEquals("첫 줄\n둘째 줄", epigraph.sentences.single().text)
        assertTrue(!body.epigraph && body.sectionBreakBefore)
    }

    @Test
    fun `모르는 버전이면 실패한다`() {
        val chapter = BookieJson.decodeFromString<ChapterDto>(json.replace("chapter/v1", "chapter/v2"))
        assertFailsWith<IllegalArgumentException> { chapter.toDomain() }
    }
}
