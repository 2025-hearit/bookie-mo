package read.book.bookie.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.bookieTextStyles

@Composable
fun BookieSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = componentColors
    val text = bookieTextStyles()
    Row(
        modifier.fillMaxWidth().heightIn(min = 34.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Text(
            title,
            Modifier.weight(1f),
            color = colors.text,
            style = text.listItem.copy(fontWeight = FontWeight.Bold),
        )
        if (actionLabel != null && onAction != null) {
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionLabel, color = colors.textMuted, style = text.supportingText)
            }
        }
    }
}

@Composable
fun BookieSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = componentColors
    val shape = RoundedCornerShape(BookieRadius.Medium)
    val text = bookieTextStyles().listItem
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = text.copy(color = colors.text),
        cursorBrush = SolidColor(BookieAccentColors.Orange),
        decorationBox = { field ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(colors.surface)
                    .border(1.dp, colors.line, shape)
                    .padding(start = 16.dp, end = if (value.isEmpty()) 16.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookieIcon(BookieIcon.Search, null, Modifier.size(18.dp), colors.textMuted)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, color = colors.textMuted, style = text)
                    field()
                }
                if (value.isNotEmpty()) {
                    Box(
                        Modifier.size(48.dp).clickable(role = Role.Button) { onValueChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        BookieIcon(
                            BookieIcon.Close,
                            clearLabel,
                            Modifier.size(16.dp),
                            colors.textMuted,
                        )
                    }
                }
            }
        },
    )
}

@Composable
fun BookieProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val amount = progress.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0f
    Box(
        modifier
            .width(200.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(componentColors.line)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(amount, 0f..1f) },
    ) {
        Box(
            Modifier
                .fillMaxWidth(amount)
                .fillMaxHeight()
                .background(BookieAccentColors.Orange, CircleShape),
        )
    }
}

enum class BookieSpeechTone { Theme, Cream }

@Composable
fun BookieSpeechBubble(
    message: String,
    modifier: Modifier = Modifier,
    tone: BookieSpeechTone = BookieSpeechTone.Theme,
) {
    val colors = componentColors
    val cream = tone == BookieSpeechTone.Cream
    Text(
        message,
        modifier
            .background(
                if (cream) BookieAccentColors.Cream else colors.surface,
                RoundedCornerShape(14.dp),
            ).padding(horizontal = 13.dp, vertical = 9.dp),
        color = if (cream) BookieAccentColors.Ink else colors.text,
        style = bookieTextStyles().supportingText,
    )
}

@Composable
fun BookieQuoteCard(
    quote: String,
    modifier: Modifier = Modifier,
    accent: Color = BookieAccentColors.Orange,
    metadata: @Composable () -> Unit = {},
) {
    val colors = componentColors
    Row(
        modifier
            .fillMaxWidth()
            .background(
                colors.surface,
                RoundedCornerShape(14.dp),
            ).padding(start = 1.dp, end = 16.dp, top = 15.dp, bottom = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(4.dp, 51.dp).background(accent, CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(quote, color = colors.text, style = bookieTextStyles().listItem)
            metadata()
        }
    }
}
