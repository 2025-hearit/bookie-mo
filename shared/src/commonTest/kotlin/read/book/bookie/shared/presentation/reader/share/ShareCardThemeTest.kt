package read.book.bookie.shared.presentation.reader.share

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class ShareCardThemeTest {
    @Test
    fun `데미안은 피그마의 표지 색을 쓴다`() {
        val theme = ShareCardTheme.of("demian")
        assertEquals(Color(0xFF0D271D), theme.nightBottom)
        assertEquals(Color(0xFF091C15), theme.nightScrim)
    }

    @Test
    fun `등록하지 않은 책은 기본색으로 그린다`() {
        val theme = ShareCardTheme.of("unknown")
        assertEquals(Color(0xFF43536B), theme.base)
    }
}
