package read.book.bookie.shared.presentation.reader.share

import read.book.bookie.shared.domain.book.Book
import read.book.bookie.shared.domain.book.Chapter
import read.book.bookie.shared.domain.book.Paragraph
import read.book.bookie.shared.domain.book.Sentence
import read.book.bookie.shared.presentation.reader.toReaderBook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// 예문은 모두 시험용으로 새로 쓴 글이다.
class SpeakerFinderTest {
    @Test
    fun `지문은 이름이 나와도 화자인 싱클레어의 문장이다`() {
        assertEquals(ShareCharacter.Sinclair, speaker("데미안이 말했다던 길을 걸었다."))
    }

    @Test
    fun `대사 뒤의 이름으로 말한 인물을 찾는다`() {
        assertEquals(ShareCharacter.Demian, speaker("“같이 가자.” 막스 데미안이 조용히 말했다."))
        assertEquals(ShareCharacter.Kromer, speaker("\"내일까지 가져와.\" 크로머가 휘파람을 불고 소리쳤다."))
        assertEquals(ShareCharacter.Sinclair, speaker("“싫어.” 내가 데미안에게 대답했다."))
    }

    @Test
    fun `대사 앞의 이름으로 말한 인물을 찾는다`() {
        assertEquals(ShareCharacter.Kromer, speaker("크로머는 웃으며 물었다. “겁나?”"))
        assertEquals(ShareCharacter.Demian, speaker("“밖을 봐.”", "데미안이 창을 가리키며 말했다:"))
    }

    @Test
    fun `대사 안에서 부른 이름은 말한 인물이 아니다`() {
        assertEquals(ShareCharacter.Demian, speaker("“크로머가 말했다고?” 데미안이 물었다."))
    }

    @Test
    fun `여러 문장으로 나뉜 대사도 같은 인물이 말한 것이다`() {
        val book = bookOf(listOf("“바람이 분다.", "문을 닫아.”", "데미안이 말했다."))
        assertEquals(ShareCharacter.Demian, book.speakerOf("c1-p001", "c1-p001-s1"))
        assertEquals(ShareCharacter.Demian, book.speakerOf("c1-p001", "c1-p001-s2"))
        assertEquals(ShareCharacter.Sinclair, book.speakerOf("c1-p001", "c1-p001-s3"))
    }

    @Test
    fun `그가 말했다면 바로 앞에 나온 인물로 본다`() {
        assertEquals(ShareCharacter.Kromer, speaker("“이리 와.” 그가 말했다.", "골목에 크로머가 서 있었다."))
        assertEquals(ShareCharacter.Kromer, speaker("“이리 와.” 하고 그가 말했다.", "골목에 크로머가 서 있었다."))
        assertEquals(ShareCharacter.Demian, speaker("“이리 와.” 그가 말했다.", "크로머가 떠나자 데미안이 다가왔다."))
    }

    @Test
    fun `누가 말했는지 모르거나 그림이 없는 인물이면 싱클레어로 둔다`() {
        assertEquals(ShareCharacter.Sinclair, speaker("“누구지?”"))
        assertEquals(ShareCharacter.Sinclair, speaker("“들어와요.” 데미안 부인이 말했다."))
        assertEquals(ShareCharacter.Sinclair, speaker("“앉게.” 그가 말했다.", "데미안을 떠올리는데 피스토리우스가 들어왔다."))
    }

    @Test
    fun `등록하지 않은 책이면 인물이 없다`() {
        assertNull(bookOf(listOf("“안녕.” 데미안이 말했다."), id = "unknown").speakerOf("c1-p001", "c1-p001-s1"))
    }

    /** 마지막 문단의 첫 문장을 말한 인물 */
    private fun speaker(
        paragraph: String,
        before: String? = null,
    ): ShareCharacter? {
        val paragraphs = listOfNotNull(before, paragraph).map { listOf(it) }
        val id = "c1-p00${paragraphs.size}"
        return bookOf(*paragraphs.toTypedArray()).speakerOf(id, "$id-s1")
    }

    private fun bookOf(
        vararg paragraphs: List<String>,
        id: String = "demian",
    ) = Book(
        id = id,
        rev = "r",
        title = "시험",
        author = null,
        chapters =
            listOf(
                Chapter(
                    1,
                    "첫 장",
                    "r1",
                    paragraphs.mapIndexed { p, sentences ->
                        val paragraphId = "c1-p00${p + 1}"
                        Paragraph(paragraphId, sentences.mapIndexed { s, text -> Sentence("$paragraphId-s${s + 1}", text) })
                    },
                ),
            ),
    ).toReaderBook()
}
