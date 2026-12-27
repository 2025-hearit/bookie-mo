package read.book.bookie.designsystem.foundation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors =
    lightColorScheme(
        background = Color(0xFFF2F3F5),
        onBackground = Color(0xFF292E36),
        surface = Color(0xFFFAFBFC),
        onSurfaceVariant = Color(0xFF5E6775),
        outline = Color(0xFF8C99AD),
        outlineVariant = Color(0xFFC8CED7),
        primary = Color(0xFF43536B),
        onPrimary = Color.White,
    )

private val DarkColors =
    darkColorScheme(
        background = Color(0xFF171A1F),
        onBackground = Color(0xFFEDF0F4),
        surface = Color(0xFF22272F),
        onSurfaceVariant = Color(0xFFAAB2BE),
        outline = Color(0xFF8C99AD),
        outlineVariant = Color(0xFF3A414C),
        primary = Color(0xFFC2CBD8),
        onPrimary = Color(0xFF242B35),
    )

@Composable
fun BookieTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
