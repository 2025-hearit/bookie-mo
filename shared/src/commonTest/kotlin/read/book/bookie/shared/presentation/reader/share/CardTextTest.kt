package read.book.bookie.shared.presentation.reader.share

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardTextTest {
    private val width: (String) -> Float = { it.length.toFloat() }

    private fun fit(text: String) =
        fitText(text, maxSize = 20, fit = TextFit(min = 10, maxHeight = 45f, maxLines = 4), maxWidth = 200f, lineHeight = 1f, unitWidth = width)

    @Test
    fun `띄어쓰기에서만 줄을 바꾼다`() {
        assertEquals(listOf("골목 끝에서", "휘파람 소리가", "들려왔다."), wrapWords("골목 끝에서 휘파람 소리가 들려왔다.", 7f, width))
    }

    @Test
    fun `한 줄보다 긴 단어는 글자 단위로 자른다`() {
        assertEquals(listOf("가", "나다라마", "바 사"), wrapWords("가 나다라마바 사", 4f, width))
    }

    @Test
    fun `짧은 문장은 가장 큰 크기로 넣는다`() {
        assertEquals(FittedText(20, listOf("짧은 문장")), fit("짧은 문장"))
    }

    @Test
    fun `긴 문장은 들어갈 때까지 글자를 줄인다`() {
        val text = List(12) { "가나다라" }.joinToString(" ")
        val fitted = fit(text)
        assertTrue(fitted.size in 10..19)
        assertEquals(text, fitted.lines.joinToString(" "))
    }

    private fun fitAll(vararg sentences: String) =
        fitSentences(sentences.toList(), maxSize = 20, fit = TextFit(min = 10, maxHeight = 45f, maxLines = 4), maxWidth = 200f, lineHeight = 1f, unitWidth = width)

    @Test
    fun `들어가는 문장까지만 넣고 문장 중간에서 끊지 않는다`() {
        val fitted = fitAll("하나 ${"가나다라 ".repeat(5)}끝.", "둘 ${"가나다라 ".repeat(5)}끝.", "셋 ${"가나다라 ".repeat(5)}끝.")
        assertEquals("하나 ${"가나다라 ".repeat(5)}끝. 둘 ${"가나다라 ".repeat(5)}끝.", fitted.lines.joinToString(" "))
    }

    @Test
    fun `첫 문장부터 넘치면 그 문장을 말줄임으로 자른다`() {
        val fitted = fitAll(List(100) { "가나다라" }.joinToString(" "), "다음.")
        assertEquals(4, fitted.lines.size)
        assertTrue(fitted.lines.last().endsWith("…"))
    }

    @Test
    fun `가장 작게 줄여도 넘치면 말줄임으로 끝난다`() {
        val fitted = fit(List(100) { "가나다라" }.joinToString(" "))
        assertEquals(10, fitted.size)
        assertEquals(4, fitted.lines.size)
        assertTrue(fitted.lines.last().endsWith("…"))
    }
}
