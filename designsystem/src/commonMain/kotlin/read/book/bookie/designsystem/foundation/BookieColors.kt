package read.book.bookie.designsystem.foundation

import androidx.compose.ui.graphics.Color

data class BookieColors(
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val text: Color,
    val textSub: Color,
    val textMuted: Color,
    val inverse: Color,
    val inverseText: Color,
) {
    companion object {
        val Light =
            BookieColors(
                background = Color(0xFFF2F3F5),
                surface = Color(0xFFFAFBFC),
                surface2 = Color(0xFFE9ECF0),
                line = Color(0xFFC8CED7),
                text = Color(0xFF292E36),
                textSub = Color(0xFF5E6775),
                textMuted = Color(0xFF8C99AD),
                inverse = Color(0xFF43536B),
                inverseText = Color.White,
            )

        val Dark =
            BookieColors(
                background = Color(0xFF171A1F),
                surface = Color(0xFF22272F),
                surface2 = Color(0xFF303844),
                line = Color(0xFF3A414C),
                text = Color(0xFFEDF0F4),
                textSub = Color(0xFFAAB2BE),
                textMuted = Color(0xFF8C99AD),
                inverse = Color(0xFFC2CBD8),
                inverseText = Color(0xFF242B35),
            )
    }
}

object BookieAccentColors {
    val Orange = Color(0xFFF05A28)
    val Yellow = Color(0xFFF2C62F)
    val Green = Color(0xFF1F5E45)
    val Purple = Color(0xFF4B3A8C)
    val Blue = Color(0xFF2F5FB3)
    val Cream = Color(0xFFFFF6EC)
    val Ink = Color(0xFF242B35)

    val OrangeTint12 = Orange.copy(alpha = 0.12f)
    val OrangeTint15 = Orange.copy(alpha = 0.15f)
}

data class BookieReaderColors(
    val background: Color,
    val text: Color,
    val subText: Color,
    val divider: Color,
    val popupBackground: Color,
    val chipBackground: Color,
    val selectionTint: Color,
    val highlightTint: Color,
) {
    companion object {
        val Light =
            BookieReaderColors(
                background = Color(0xFFFBFBFA),
                text = Color(0xFF2A2B2D),
                subText = Color(0xFF8E9196),
                divider = Color(0xFFE8E8E6),
                popupBackground = Color.White,
                chipBackground = Color(0xFFF3F4F6),
                selectionTint = Color(0xFF5F82BE),
                highlightTint = Color(0xFFF0B93A),
            )

        val Dark =
            BookieReaderColors(
                background = Color(0xFF1B1E23),
                text = Color(0xFFD9DADC),
                subText = Color(0xFF8B9099),
                divider = Color(0xFF2B2F35),
                popupBackground = Color(0xFF262A30),
                chipBackground = Color(0xFF30353C),
                selectionTint = Color(0xFFA9B9D3),
                highlightTint = Color(0xFFE3B34C),
            )
    }
}
