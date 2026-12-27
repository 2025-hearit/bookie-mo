package read.book.bookie.designsystem.foundation

import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import read.book.bookie.designsystem.generated.resources.Res
import read.book.bookie.designsystem.generated.resources.pretendard_bold
import read.book.bookie.designsystem.generated.resources.pretendard_extra_bold
import read.book.bookie.designsystem.generated.resources.pretendard_medium
import read.book.bookie.designsystem.generated.resources.pretendard_regular
import read.book.bookie.designsystem.generated.resources.unbounded_bold

@Composable
fun BookieTypography(content: @Composable (brandFont: FontFamily) -> Unit) {
    val brandFont = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold))
    ProvideTextStyle(TextStyle(fontFamily = pretendardFontFamily())) {
        content(brandFont)
    }
}

@Composable
fun bookieTextStyles(): BookieTextStyles {
    val pretendard = pretendardFontFamily()
    return remember(pretendard) { BookieTextStyles(pretendard) }
}

class BookieTextStyles internal constructor(
    private val pretendard: FontFamily,
) {
    val overline = style(10, FontWeight.Medium, lineHeight = 1.4.em, letterSpacing = 0.12.em)
    val displayLarge = style(34, FontWeight.Medium, lineHeight = 1.3.em, letterSpacing = (-0.02).em)
    val headingLarge =
        style(28, FontWeight.Medium, lineHeight = 1.35.em, letterSpacing = (-0.015).em)
    val headingMedium =
        style(22, FontWeight.Medium, lineHeight = 1.4.em, letterSpacing = (-0.01).em)
    val headingSmall = style(18, FontWeight.Bold, lineHeight = 1.4.em, letterSpacing = (-0.005).em)
    val bodyReader = style(19, FontWeight.Normal, lineHeight = 1.8.em)
    val bodyLarge = style(16, FontWeight.Normal, lineHeight = 1.6.em)
    val bodyMedium = style(14, FontWeight.Normal, lineHeight = 1.6.em)
    val bodySmall = style(12, FontWeight.Normal, lineHeight = 1.5.em)
    val labelLarge = style(16, FontWeight.Medium, lineHeight = 1.4.em)
    val labelMedium = style(14, FontWeight.Medium, lineHeight = 1.4.em)
    val labelSmall = style(12, FontWeight.Medium, lineHeight = 1.4.em)
    val brandLogo = style(26, FontWeight.Bold, lineHeight = 1.em, letterSpacing = (-0.04).em)
    val bookCoverTitle =
        style(14, FontWeight.Bold, lineHeight = 1.1.em, fontFamily = bookCoverFontFamily)
    val bookSpine = style(16, FontWeight.Bold, lineHeight = 1.2.em)

    val screenTitle = style(27, FontWeight.ExtraBold)
    val stateTitle = style(22, FontWeight.ExtraBold)
    val sheetOrCardTitle = style(18, FontWeight.ExtraBold)
    val headerTitle = style(16, FontWeight.Bold)
    val listItem = style(15, FontWeight.Medium)
    val bodyValue = style(14, FontWeight.Normal)
    val supportingText = style(13, FontWeight.Normal)
    val caption = style(12, FontWeight.Normal)
    val tabOrBadgeLabel = style(11, FontWeight.Bold)

    private fun style(
        size: Int,
        weight: FontWeight,
        lineHeight: TextUnit = TextUnit.Unspecified,
        letterSpacing: TextUnit = 0.em,
        fontFamily: FontFamily = pretendard,
    ): TextStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontSize = size.sp,
            fontWeight = weight,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
        )
}

@Composable
private fun pretendardFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.pretendard_regular, FontWeight.Normal),
        Font(Res.font.pretendard_medium, FontWeight.Medium),
        Font(Res.font.pretendard_bold, FontWeight.Bold),
        Font(Res.font.pretendard_extra_bold, FontWeight.ExtraBold),
    )

internal expect val bookCoverFontFamily: FontFamily
