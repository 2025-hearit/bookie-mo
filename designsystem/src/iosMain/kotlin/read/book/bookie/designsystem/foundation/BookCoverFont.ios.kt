package read.book.bookie.designsystem.foundation

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.SystemFont
import platform.UIKit.UIFont

@OptIn(ExperimentalTextApi::class)
internal actual val bookCoverFontFamily: FontFamily by lazy {
    if (UIFont.fontWithName("Georgia-Bold", size = 14.0) != null) {
        FontFamily(SystemFont("Georgia", weight = FontWeight.Bold))
    } else {
        FontFamily.Serif
    }
}
