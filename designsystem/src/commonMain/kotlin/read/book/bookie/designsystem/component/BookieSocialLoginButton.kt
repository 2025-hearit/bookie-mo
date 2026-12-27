package read.book.bookie.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.bookieTextStyles

enum class BookieSocialLoginStyle(
    internal val background: Color,
    internal val foreground: Color,
    internal val border: Color = Color.Transparent,
) {
    AppleWhite(Color.White, Color.Black),
    AppleBlack(Color.Black, Color.White),
    AppleOutline(Color.White, Color.Black, Color.Black),
    GoogleLight(Color.White, Color(0xFF1F1F1F), Color(0xFF747775)),
    GoogleDark(Color(0xFF131314), Color(0xFFE3E3E3), Color(0xFF8E918F)),
    GoogleNeutral(Color(0xFFF2F2F2), Color(0xFF1F1F1F)),
}

/** Supply the sign-in provider's official logo for the chosen style. */
@Composable
fun BookieSocialLoginButton(
    label: String,
    style: BookieSocialLoginStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    logo: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(BookieRadius.Medium)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 49.dp)
            .clip(shape)
            .background(style.background)
            .border(1.dp, style.border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { logo() }
        Text(
            label,
            color = if (enabled) style.foreground else style.foreground.copy(alpha = 0.55f),
            style = bookieTextStyles().headerTitle,
        )
    }
}
