package read.book.bookie.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.bookieTextStyles

enum class BookieStatus(
    internal val icon: BookieIcon,
) {
    Card(BookieIcon.Card),
    Done(BookieIcon.Check),
    Error(BookieIcon.Alert),
}

@Composable
fun BookieStatusIcon(
    status: BookieStatus,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(72.dp).background(BookieAccentColors.OrangeTint12, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        BookieIcon(status.icon, null, Modifier.size(32.dp), BookieAccentColors.Orange)
    }
}

@Composable
fun BookieEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    status: BookieStatus? = null,
    illustration: @Composable (() -> Unit)? = null,
    action: @Composable () -> Unit = {},
) {
    val colors = componentColors
    val text = bookieTextStyles()
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            status != null -> {
                val fill =
                    if (status == BookieStatus.Done) BookieAccentColors.Orange.copy(alpha = 0.14f) else colors.surface
                val icon = if (status == BookieStatus.Error) BookieIcon.Close else status.icon
                val tint =
                    if (status == BookieStatus.Done) BookieAccentColors.Orange else colors.textSub
                Box(
                    Modifier.size(64.dp).background(fill, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BookieIcon(icon, null, Modifier.size(26.dp), tint)
                }
            }

            illustration != null -> {
                illustration()
            }

            else -> {
                Box(
                    Modifier.size(64.dp).background(colors.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BookieIcon(BookieIcon.Search, null, Modifier.size(26.dp), colors.textSub)
                }
            }
        }
        Text(
            title,
            color = colors.text,
            style = text.sheetOrCardTitle,
            textAlign = TextAlign.Center,
        )
        Text(message, color = colors.textSub, style = text.bodyValue, textAlign = TextAlign.Center)
        action()
    }
}

@Composable
fun BookieToast(
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = componentColors
    Text(
        message,
        modifier
            .background(colors.text, RoundedCornerShape(22.dp))
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 20.dp, vertical = 13.dp),
        color = colors.background,
        style = bookieTextStyles().labelMedium,
    )
}

/** [content]는 시트의 세로 스크롤 안에서 측정되므로, 자체 세로 스크롤이 있으면 높이를 제한해야 합니다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookieBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = componentColors
    val text = bookieTextStyles()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = colors.surface,
        contentColor = colors.text,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 20.dp)
                    .size(36.dp, 4.dp)
                    .background(colors.line, CircleShape),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, color = colors.text, style = text.sheetOrCardTitle)
                if (message != null) Text(message, color = colors.textSub, style = text.bodyValue)
            }
            content()
            action()
        }
    }
}

@Composable
fun BookieDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String? = null,
) {
    val colors = componentColors
    val text = bookieTextStyles()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier
                    .widthIn(max = 320.dp)
                    .width(320.dp)
                    .background(colors.surface, RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, color = colors.text, style = text.sheetOrCardTitle)
                    Text(message, color = colors.textSub, style = text.bodyValue)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dismissLabel != null) {
                        BookieButton(
                            dismissLabel,
                            onDismiss,
                            Modifier.weight(1f),
                            style = BookieButtonStyle.Secondary,
                            minHeight = 48.dp,
                        )
                    }
                    BookieButton(confirmLabel, onConfirm, Modifier.weight(1f), minHeight = 48.dp)
                }
            }
        }
    }
}
