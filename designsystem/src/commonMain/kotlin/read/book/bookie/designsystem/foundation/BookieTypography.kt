package read.book.bookie.designsystem.foundation

import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font
import read.book.bookie.designsystem.generated.resources.Res
import read.book.bookie.designsystem.generated.resources.pretendard_bold
import read.book.bookie.designsystem.generated.resources.pretendard_extra_bold
import read.book.bookie.designsystem.generated.resources.pretendard_medium
import read.book.bookie.designsystem.generated.resources.pretendard_regular
import read.book.bookie.designsystem.generated.resources.unbounded_bold

@Composable
fun BookieTypography(content: @Composable (brandFont: FontFamily) -> Unit) {
    val bodyFont =
        FontFamily(
            Font(Res.font.pretendard_regular, FontWeight.Normal),
            Font(Res.font.pretendard_medium, FontWeight.Medium),
            Font(Res.font.pretendard_bold, FontWeight.Bold),
            Font(Res.font.pretendard_extra_bold, FontWeight.ExtraBold),
        )
    val brandFont = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold))

    ProvideTextStyle(TextStyle(fontFamily = bodyFont)) {
        content(brandFont)
    }
}
