package read.book.bookie.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing
import read.book.bookie.designsystem.foundation.bookieTextStyles

enum class BookieButtonStyle { Primary, Secondary, Text }

@Composable
fun BookieButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BookieButtonStyle = BookieButtonStyle.Primary,
    enabled: Boolean = true,
    minHeight: Dp = if (style == BookieButtonStyle.Text) 48.dp else BookieSpacing.ButtonHeight,
) {
    val colors = componentColors
    val background =
        when {
            style == BookieButtonStyle.Text -> colors.background
            enabled && style == BookieButtonStyle.Primary -> BookieAccentColors.Orange
            else -> colors.surface
        }
    val text =
        when {
            !enabled -> colors.textMuted
            style == BookieButtonStyle.Primary -> Color.White
            style == BookieButtonStyle.Text -> colors.textSub
            else -> colors.text
        }
    val shape = RoundedCornerShape(BookieRadius.Medium)
    Box(
        modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = BookieSpacing.Space16, vertical = BookieSpacing.Space8),
        contentAlignment = Alignment.Center,
    ) {
        val styles = bookieTextStyles()
        Text(
            label,
            color = text,
            style = if (style == BookieButtonStyle.Text) styles.labelMedium else styles.headerTitle,
        )
    }
}

@Composable
fun BookieInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = componentColors
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val shape = RoundedCornerShape(BookieRadius.Medium)
    val textStyle = bookieTextStyles().labelLarge
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        textStyle = textStyle.copy(color = if (enabled) colors.text else colors.textMuted),
        interactionSource = interactions,
        cursorBrush = SolidColor(BookieAccentColors.Orange),
        decorationBox = { field ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .background(colors.surface, shape)
                    .border(1.dp, if (focused) BookieAccentColors.Orange else colors.line, shape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, color = colors.textMuted, style = textStyle)
                field()
            }
        },
    )
}

@Composable
fun BookieToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = componentColors
    Box(
        modifier.size(48.dp).toggleable(
            checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(44.dp, 26.dp)
                .background(
                    if (checked && enabled) BookieAccentColors.Orange else colors.line,
                    CircleShape,
                ).padding(horizontal = 2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(22.dp).background(Color.White, CircleShape))
        }
    }
}

@Composable
fun BookieCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = componentColors
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier.size(48.dp).toggleable(
            checked,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val fill = if (enabled) BookieAccentColors.Orange else colors.line
        Box(
            Modifier.size(20.dp).then(
                if (checked) {
                    Modifier.background(fill, shape)
                } else {
                    Modifier.border(
                        1.dp,
                        colors.textMuted,
                        shape,
                    )
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                BookieIcon(
                    BookieIcon.CheckboxCheck,
                    null,
                    Modifier.size(20.dp),
                    Color.White,
                )
            }
        }
    }
}

@Composable
fun BookieChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = componentColors
    Box(
        modifier
            .heightIn(min = 48.dp)
            .selectable(selected, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val fill = if (selected) colors.text else colors.background
        Text(
            label,
            modifier =
                Modifier
                    .background(fill, CircleShape)
                    .then(
                        if (selected) {
                            Modifier
                        } else {
                            Modifier.border(
                                1.dp,
                                colors.line,
                                CircleShape,
                            )
                        },
                    ).heightIn(min = if (selected) 32.dp else 34.dp)
                    .padding(
                        horizontal = if (selected) 14.dp else 15.dp,
                        vertical = if (selected) 8.dp else 9.dp,
                    ),
            style = bookieTextStyles().supportingText.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) colors.background else colors.textSub,
        )
    }
}

@Composable
fun BookieBadge(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = true,
) {
    val fill = if (accent) BookieAccentColors.Orange else componentColors.textMuted
    Text(
        label,
        modifier
            .background(fill.copy(alpha = 0.15f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = fill,
        style = bookieTextStyles().tabOrBadgeLabel,
    )
}
