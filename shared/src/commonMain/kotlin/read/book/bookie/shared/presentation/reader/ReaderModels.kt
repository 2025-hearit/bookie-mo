package read.book.bookie.shared.presentation.reader

import androidx.compose.ui.graphics.Color
import read.book.bookie.designsystem.foundation.BookieReaderColors
import read.book.bookie.shared.domain.book.BookCharacter

/** 책 안의 위치: 챕터 / 블록 / 블록 안 글자 오프셋. */
data class ReadingPosition(val chapter: Int = 0, val block: Int = 0, val offset: Int = 0) : Comparable<ReadingPosition> {
    override fun compareTo(other: ReadingPosition): Int =
        compareValuesBy(this, other, { it.chapter }, { it.block }, { it.offset })
}

/** 좋아요 / 메모. 문장 하나에 붙는다. [paragraphId] 는 그 문장이 든 문단(`c1-p003`). */
data class Annotation(
    val id: String,
    val paragraphId: String,
    val sentenceId: String,
    /** 문장 글 */
    val text: String,
    val liked: Boolean = false,
    val memo: String? = null,
) {
    val isEmpty: Boolean get() = !liked && memo.isNullOrBlank()
}

/** 길게 누른 문장 위에 뜨는 팝업. anchorTop/Bottom 은 리더 영역 기준 px. */
data class PopupState(
    val paragraphId: String,
    /** 누른 문장. 좋아요·메모가 여기에 붙고, 이 문장의 장면으로 인물을 찾는다. */
    val sentenceId: String,
    /** 누른 문장 글 */
    val text: String,
    val anchorTop: Float,
    val anchorBottom: Float,
    val characters: PopupCharacters = PopupCharacters.Loading,
)

/** 팝업의 「이 장면의 인물」 */
sealed interface PopupCharacters {
    data object Loading : PopupCharacters

    data object Failed : PopupCharacters

    data class Loaded(val list: List<BookCharacter>) : PopupCharacters
}

/** Figma 「세계문학」 02/03 화면(다크, L·라이트) 기준 색상. */
data class ReaderPalette(
    val background: Color,
    val text: Color,
    val subText: Color,
    val divider: Color,
    val popupBackground: Color,
    val popupBorder: Color,
    val chipBackground: Color,
    val selectionTint: Color,
    val highlightTint: Color,
) {
    private constructor(colors: BookieReaderColors, popupBorder: Color) : this(
        background = colors.background,
        text = colors.text,
        subText = colors.subText,
        divider = colors.divider,
        popupBackground = colors.popupBackground,
        popupBorder = popupBorder,
        chipBackground = colors.chipBackground,
        selectionTint = colors.selectionTint,
        highlightTint = colors.highlightTint,
    )

    companion object {
        val Dark = ReaderPalette(BookieReaderColors.Dark, popupBorder = Color(0xFF363B42))
        val Light = ReaderPalette(BookieReaderColors.Light, popupBorder = Color(0xFFE6E7E9))

        fun of(dark: Boolean) = if (dark) Dark else Light
    }
}

/** [start] 부터 [end] 전까지(마지막 페이지면 [end] 가 null) 안에 있는 위치인지 */
fun ReadingPosition.isWithin(
    start: ReadingPosition,
    end: ReadingPosition?,
): Boolean = this >= start && (end == null || this < end)
