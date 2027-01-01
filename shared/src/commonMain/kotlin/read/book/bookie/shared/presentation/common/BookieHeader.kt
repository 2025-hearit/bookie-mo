package read.book.bookie.shared.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_search
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieIcon
import read.book.bookie.designsystem.component.BookieIconButton
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing
import read.book.bookie.designsystem.component.BookieHeader as DesignSystemHeader

@Composable
internal fun BookieHeader(
    brandFont: FontFamily,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.background,
    actionIcon: BookieIcon = BookieIcon.Search,
    actionLabel: String = stringResource(Res.string.home_search),
    onAction: (() -> Unit)? = null,
    trailingAction: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    DesignSystemHeader(modifier = modifier, containerColor = containerColor) {
        Row(
            modifier = Modifier.weight(1f).padding(start = BookieSpacing.Space8),
            horizontalArrangement = Arrangement.spacedBy(BookieSpacing.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(28.dp)
                        .background(colors.primary, RoundedCornerShape(BookieRadius.Small)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "B",
                    modifier = Modifier.clearAndSetSemantics {},
                    color = colors.onPrimary,
                    fontFamily = brandFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Text(
                text = "Bookie",
                color = colors.onBackground,
                fontFamily = brandFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (-0.72).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BookieIconButton(
            icon = actionIcon,
            label = actionLabel,
            onClick = { onAction?.invoke() },
            enabled = onAction != null,
        )
        trailingAction()
    }
}
