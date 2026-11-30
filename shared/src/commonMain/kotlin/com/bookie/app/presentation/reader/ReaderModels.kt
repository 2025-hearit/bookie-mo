package com.bookie.app.presentation.reader

import androidx.compose.ui.graphics.Color
import com.bookie.app.domain.book.BookCharacter

/** 커스텀 리더 보기 설정 (글자 크기, 줄 간격, 테마, 넘김 방식). */
data class ReaderSettings(
    val dark: Boolean = true,
    val fontScale: Float = 1.0f,
    /** 줄 간격이 정해지지 않은 블록(본문)에 쓰는 줄 간격 배수 */
    val lineHeight: Float = 1.9f,
    val scroll: Boolean = false,
)

/** 책 안의 위치: 챕터 / 블록 / 블록 안 글자 오프셋. */
data class ReadingPosition(val chapter: Int = 0, val block: Int = 0, val offset: Int = 0) : Comparable<ReadingPosition> {
    override fun compareTo(other: ReadingPosition): Int =
        compareValuesBy(this, other, { it.chapter }, { it.block }, { it.offset })
}

/** 좋아요 / 메모. 문단 id(`c1-p003`)로 문단을 가리킨다. */
data class Annotation(
    val id: String,
    val paragraphId: String,
    val text: String,
    val liked: Boolean = false,
    val memo: String? = null,
) {
    val isEmpty: Boolean get() = !liked && memo.isNullOrBlank()
}

/** 문단 위에 뜨는 팝업. anchorTop/Bottom 은 리더 영역 기준 px. */
data class PopupState(
    val paragraphId: String,
    /** 문단의 첫 문장. 이 문장의 장면으로 인물을 찾는다. */
    val sentenceId: String,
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
    companion object {
        val Dark = ReaderPalette(
            background = Color(0xFF1B1E23),
            text = Color(0xFFD9DADC),
            subText = Color(0xFF8B9099),
            divider = Color(0xFF2B2F35),
            popupBackground = Color(0xFF262A30),
            popupBorder = Color(0xFF363B42),
            chipBackground = Color(0xFF30353C),
            selectionTint = Color(0xFFA9B9D3),
            highlightTint = Color(0xFFE3B34C),
        )
        val Light = ReaderPalette(
            background = Color(0xFFFBFBFA),
            text = Color(0xFF2A2B2D),
            subText = Color(0xFF8E9196),
            divider = Color(0xFFE8E8E6),
            popupBackground = Color(0xFFFFFFFF),
            popupBorder = Color(0xFFE6E7E9),
            chipBackground = Color(0xFFF3F4F6),
            selectionTint = Color(0xFF5F82BE),
            highlightTint = Color(0xFFF0B93A),
        )

        fun of(dark: Boolean) = if (dark) Dark else Light
    }
}
