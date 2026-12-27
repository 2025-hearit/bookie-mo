package read.book.bookie.designsystem.foundation

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalBookieColors = staticCompositionLocalOf<BookieColors?> { null }

private val LightColors = lightColorScheme().withBookieColors(BookieColors.Light)
private val DarkColors = darkColorScheme().withBookieColors(BookieColors.Dark)

private fun ColorScheme.withBookieColors(colors: BookieColors): ColorScheme =
    copy(
        background = colors.background,
        onBackground = colors.text,
        surface = colors.surface,
        onSurfaceVariant = colors.textSub,
        outline = colors.textMuted,
        outlineVariant = colors.line,
        primary = colors.inverse,
        onPrimary = colors.inverseText,
        // ColorScheme.copy는 primary가 바뀌어도 surfaceTint를 다시 계산하지 않는다.
        surfaceTint = colors.inverse,
    )

@Composable
fun BookieTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) BookieColors.Dark else BookieColors.Light
    CompositionLocalProvider(LocalBookieColors provides palette) {
        MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
    }
}
