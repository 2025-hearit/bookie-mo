package read.book.bookie.shared.presentation.home

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeCharacterTest {
    @Test
    fun `받침이 있는 이름을 구분한다`() {
        assertTrue("데미안".endsWithFinalConsonant())
        assertTrue("피조물".endsWithFinalConsonant())
        assertFalse("다아시".endsWithFinalConsonant())
        assertFalse("그레고르".endsWithFinalConsonant())
        assertFalse("Demian".endsWithFinalConsonant())
        assertFalse("".endsWithFinalConsonant())
    }
}
