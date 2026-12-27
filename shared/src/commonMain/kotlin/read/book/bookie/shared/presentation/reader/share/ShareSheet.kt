package read.book.bookie.shared.presentation.reader.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_share_save_image
import bookie.shared.generated.resources.reader_share_send
import bookie.shared.generated.resources.reader_share_style_marker
import bookie.shared.generated.resources.reader_share_style_night
import bookie.shared.generated.resources.reader_share_style_paper
import bookie.shared.generated.resources.reader_share_subtitle
import bookie.shared.generated.resources.reader_share_title
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.shared.presentation.common.share.SaveResult
import read.book.bookie.shared.presentation.common.share.rememberImageShareLauncher
import read.book.bookie.shared.presentation.common.share.toPngBytes
import read.book.bookie.shared.presentation.reader.ReaderPalette
import read.book.bookie.shared.presentation.reader.ShareCardStyle
import read.book.bookie.shared.presentation.reader.ShareResult
import read.book.bookie.shared.presentation.reader.ShareState
import read.book.bookie.shared.presentation.reader.ui.ReaderIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 문장 카드 시트: 카드 미리보기, 스타일 고르기, 이미지 저장 / 공유하기.
 *
 * 미리보기를 그대로 PNG 로 떠서 보내므로 보이는 카드와 보내는 카드가 같다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareSheet(
    share: ShareState,
    palette: ReaderPalette,
    onStyle: (ShareCardStyle) -> Unit,
    onResult: (ShareResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val launcher = rememberImageShareLauncher()
    val cardLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val fileName = "bookie-${share.paragraphId}-${share.style.name.lowercase()}.png"

    fun export(action: suspend (ByteArray) -> ShareResult?) {
        if (busy) return
        busy = true
        scope.launch {
            val result =
                try {
                    action(cardLayer.toImageBitmap().toPngBytes())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    ShareResult.Failed
                }
            busy = false
            result?.let(onResult)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.popupBackground,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(ReaderIcons.Share, null, tint = palette.text, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.reader_share_title), color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.reader_share_subtitle), color = palette.subText, fontSize = 12.sp)
            Spacer(Modifier.height(20.dp))

            ShareCard(
                share = share,
                modifier =
                    Modifier
                        .width(248.dp)
                        .drawWithContent {
                            cardLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(cardLayer)
                        },
            )

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ShareCardStyle.entries.forEach { style ->
                    StyleDot(style, selected = style == share.style, palette = palette) { onStyle(style) }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth().alpha(if (busy) 0.5f else 1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetButton(
                    label = stringResource(Res.string.reader_share_save_image),
                    icon = ReaderIcons.Download,
                    filled = false,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                ) {
                    export { png ->
                        when (launcher.saveToPhotos(png, fileName)) {
                            SaveResult.Saved -> ShareResult.Saved
                            SaveResult.Unavailable -> ShareResult.SaveUnavailable
                            SaveResult.Failed -> ShareResult.SaveFailed
                        }
                    }
                }
                SheetButton(
                    label = stringResource(Res.string.reader_share_send),
                    icon = ReaderIcons.Share,
                    filled = true,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                ) {
                    export { png ->
                        launcher.share(png, fileName)
                        null
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleDot(
    style: ShareCardStyle,
    selected: Boolean,
    palette: ReaderPalette,
    onClick: () -> Unit,
) {
    val colors = ShareCardColors.of(style)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .border(if (selected) 2.dp else 1.dp, if (selected) palette.text else palette.popupBorder, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(colors.background)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(8.dp).graphicsLayer { rotationZ = 45f }.background(colors.marker ?: colors.accent))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(
                when (style) {
                    ShareCardStyle.Night -> Res.string.reader_share_style_night
                    ShareCardStyle.Paper -> Res.string.reader_share_style_paper
                    ShareCardStyle.Marker -> Res.string.reader_share_style_marker
                },
            ),
            color = if (selected) palette.text else palette.subText, fontSize = 10.sp)
    }
}

@Composable
private fun SheetButton(
    label: String,
    icon: ImageVector,
    filled: Boolean,
    palette: ReaderPalette,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val content = if (filled) palette.popupBackground else palette.text
    Row(
        modifier
            .height(48.dp)
            .clip(shape)
            .background(if (filled) palette.text else Color.Transparent)
            .border(1.dp, palette.text.copy(alpha = if (filled) 1f else 0.3f), shape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = content, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
