package read.book.bookie.shared.presentation.reader.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_share_save_image
import bookie.shared.generated.resources.reader_share_send
import bookie.shared.generated.resources.reader_share_style_marker
import bookie.shared.generated.resources.reader_share_style_night
import bookie.shared.generated.resources.reader_share_style_woodcut
import bookie.shared.generated.resources.reader_share_subtitle
import bookie.shared.generated.resources.reader_share_title
import bookie.shared.generated.resources.reader_share_tone_book
import bookie.shared.generated.resources.reader_share_tone_ink
import bookie.shared.generated.resources.reader_share_tone_paper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieAvatar
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieColors
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.foundation.BookieTypography
import read.book.bookie.shared.presentation.common.share.SaveResult
import read.book.bookie.shared.presentation.common.share.rememberImageShareLauncher
import read.book.bookie.shared.presentation.common.share.toPngBytes
import read.book.bookie.shared.presentation.reader.ShareCardStyle
import read.book.bookie.shared.presentation.reader.ShareCardTone
import read.book.bookie.shared.presentation.reader.ShareResult
import read.book.bookie.shared.presentation.reader.ShareState
import read.book.bookie.shared.presentation.reader.ui.ReaderIcons

/** 시트가 차지하는 화면 높이의 비율. 위로 리더의 상단 바가 보인다. (Figma 826 / 932) */
private const val SHEET_HEIGHT_RATIO = 826f / 932f

/** 카드, 버튼 위 여백, 시트 아래 여백을 뺀 나머지(손잡이·제목·스타일·버튼)의 높이 */
private val SHEET_FIXED_HEIGHT = 291.dp
private val DRAG_HANDLE_HEIGHT = 33.5.dp
private val MIN_CARD_HEIGHT = 230.dp
private val MIN_BUTTON_GAP = 24.dp
private val MAX_BUTTON_GAP = 69.dp

/** 인물 고르기 한 줄의 높이 */
private val CHARACTERS_HEIGHT = 48.dp

/** 판화 색 동그라미 하나의 누르는 크기 */
private val TONE_SIZE = 48.dp

/** 스타일을 누를 때 눌림 표시가 썸네일과 글자 바깥으로 퍼지는 여백 */
private val STYLE_TOUCH_PADDING = 10.dp

/**
 * 문장 카드 시트: 카드 미리보기, 스타일(판화는 색도)과 인물 고르기, 이미지 저장 / 공유하기.
 *
 * 미리보기와 같은 카드를 화면 밖에서 [CardExportSize] 로 그려 PNG 로 보낸다.
 *
 * @param dark 리더의 테마. 시스템 테마와 다를 수 있다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareSheet(
    share: ShareState,
    dark: Boolean,
    snackbar: SnackbarHostState,
    onStyle: (ShareCardStyle) -> Unit,
    onTone: (ShareCardTone) -> Unit,
    onCharacter: (ShareCharacter) -> Unit,
    onResult: (ShareResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val launcher = rememberImageShareLauncher()
    val cardLayer = rememberGraphicsLayer()
    val storyLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val characters = ShareCast.of(share.bookId)?.characters.orEmpty()
    val showTones = share.style == ShareCardStyle.Woodcut
    val fileName =
        listOfNotNull("bookie", share.paragraphId, share.style.name, share.tone.name.takeIf { showTones }, share.character?.name)
            .joinToString("-", postfix = ".png")
            .lowercase()

    fun export(action: suspend () -> ShareResult?) {
        if (busy) return
        busy = true
        scope.launch {
            val result =
                try {
                    action()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    ShareResult.Failed
                }
            busy = false
            result?.let(onResult)
        }
    }

    BookieTheme(dark) {
        val colors = MaterialTheme.colorScheme
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            containerColor = colors.surface,
            contentColor = colors.onBackground,
            scrimColor = Color.Black.copy(alpha = 0.5f),
            contentWindowInsets = { WindowInsets(0) },
            dragHandle = {
                Box(Modifier.padding(top = 14.dp, bottom = 15.5.dp).size(36.dp, 4.dp).background(colors.outlineVariant, RoundedCornerShape(2.dp)))
            },
        ) {
            BookieTypography {
                // 낮은 화면에서는 버튼 위 여백과 카드를 차례로 줄이고, 그래도 넘치면 시트 안에서 스크롤한다.
                val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
                val sheetHeight = windowHeight * SHEET_HEIGHT_RATIO
                val bottomPadding = maxOf(40.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp)
                val charactersHeight = if (characters.isEmpty()) 0.dp else CHARACTERS_HEIGHT
                val tonesHeight = if (showTones) TONE_SIZE else 0.dp
                val flexible = sheetHeight - SHEET_FIXED_HEIGHT - bottomPadding - charactersHeight - tonesHeight
                val cardHeight = (flexible - MIN_BUTTON_GAP).coerceIn(MIN_CARD_HEIGHT, CARD_HEIGHT)
                val buttonGap = (flexible - cardHeight).coerceIn(MIN_BUTTON_GAP, MAX_BUTTON_GAP)
                Box(Modifier.heightIn(max = sheetHeight - DRAG_HANDLE_HEIGHT)) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = bottomPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            stringResource(Res.string.reader_share_title),
                            color = colors.onBackground,
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            letterSpacing = (-0.4).sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(Res.string.reader_share_subtitle),
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp,
                        )
                        Spacer(Modifier.height(14.5.dp))

                        Box {
                            OffscreenRecorder(cardLayer, CardExportSize) {
                                ShareCard(share, width = with(LocalDensity.current) { CardExportSize.width.toDp() })
                            }
                            OffscreenRecorder(storyLayer, StoryExportSize) { ShareStory(share) }
                            Box(Modifier.shareCardShadow()) {
                                ShareCard(share, width = cardHeight * (CARD_WIDTH / CARD_HEIGHT))
                            }
                        }

                        Spacer(Modifier.height(32.dp - STYLE_TOUCH_PADDING))
                        Row(Modifier.selectableGroup()) {
                            ShareCardStyle.entries.forEach { style ->
                                StyleOption(share.bookId, share.character, style, selected = style == share.style) { onStyle(style) }
                            }
                        }
                        if (showTones) {
                            val theme = ShareCardTheme.of(share.bookId)
                            Row(Modifier.selectableGroup()) {
                                ShareCardTone.entries.forEach { tone ->
                                    ToneOption(tone, theme.woodcut(tone).background, selected = tone == share.tone) { onTone(tone) }
                                }
                            }
                        }
                        if (characters.isNotEmpty()) {
                            Row(
                                Modifier.height(CHARACTERS_HEIGHT).horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp).selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                characters.forEach { character ->
                                    CharacterOption(character, selected = character == share.character) { onCharacter(character) }
                                }
                            }
                        }

                        Box(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = buttonGap - STYLE_TOUCH_PADDING).alpha(if (busy) 0.5f else 1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SheetButton(
                                    label = stringResource(Res.string.reader_share_save_image),
                                    icon = ReaderIcons.SaveImage,
                                    filled = false,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    export {
                                        // 카드만 있는 것과 배경까지 있는 스토리용, 두 장을 저장한다.
                                        val story = launcher.saveToPhotos(storyLayer.toPng(), "story-$fileName")
                                        val result = if (story == SaveResult.Saved) launcher.saveToPhotos(cardLayer.toPng(), fileName) else story
                                        when (result) {
                                            SaveResult.Saved -> ShareResult.Saved
                                            SaveResult.Unavailable -> ShareResult.SaveUnavailable
                                            SaveResult.Failed -> ShareResult.SaveFailed
                                        }
                                    }
                                }
                                SheetButton(
                                    label = stringResource(Res.string.reader_share_send),
                                    icon = ReaderIcons.SendImage,
                                    filled = true,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    export {
                                        launcher.share(cardLayer.toPng(), storyLayer.toPng(), fileName)
                                        null
                                    }
                                }
                            }
                            // 안내가 떠도 버튼이 밀리지 않게 자리를 차지하지 않고 위로 겹친다.
                            SnackbarHost(
                                snackbar,
                                Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom, unbounded = true),
                            ) {
                                // SnackbarHost 는 나타나고 사라지는 동안 내용 크기로 자르므로 그림자가 들어갈 여백을 안쪽에 둔다.
                                ShareToast(it.visuals.message, dark, Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 62.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun GraphicsLayer.toPng(): ByteArray = toImageBitmap().toPngBytes()

/** 화면에는 보이지 않게 [size] 픽셀 크기로 그려 [layer] 에만 담는다. */
@Composable
private fun OffscreenRecorder(
    layer: GraphicsLayer,
    size: IntSize,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .clearAndSetSemantics {}
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixed(size.width, size.height))
                layout(0, 0) { placeable.place(0, 0) }
            }.drawWithContent { layer.record { this@drawWithContent.drawContent() } },
    ) { content() }
}

@Composable
private fun StyleOption(
    bookId: String,
    character: ShareCharacter?,
    style: ShareCardStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(STYLE_TOUCH_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .border(2.dp, if (selected) BookieAccentColors.Orange else Color.Transparent, RoundedCornerShape(13.dp))
                .padding(5.dp),
        ) { ShareCardThumbnail(bookId, character, style) }
        Spacer(Modifier.height(7.dp))
        Text(
            stringResource(
                when (style) {
                    ShareCardStyle.Night -> Res.string.reader_share_style_night
                    ShareCardStyle.Marker -> Res.string.reader_share_style_marker
                    ShareCardStyle.Woodcut -> Res.string.reader_share_style_woodcut
                },
            ),
            color = if (selected) colors.onBackground else colors.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** 판화 카드의 색을 고르는 동그라미 */
@Composable
private fun ToneOption(
    tone: ShareCardTone,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label =
        stringResource(
            when (tone) {
                ShareCardTone.Paper -> Res.string.reader_share_tone_paper
                ShareCardTone.Ink -> Res.string.reader_share_tone_ink
                ShareCardTone.Book -> Res.string.reader_share_tone_book
            },
        )
    Box(
        Modifier
            .size(TONE_SIZE)
            .clip(CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(34.dp).border(2.dp, if (selected) BookieAccentColors.Orange else Color.Transparent, CircleShape))
        Box(Modifier.size(24.dp).background(color, CircleShape).border(1.dp, Color(0x998C99AD), CircleShape))
    }
}

/** 얼굴과 이름이 있는 알약 모양 선택 버튼 */
@Composable
private fun CharacterOption(
    character: ShareCharacter,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .height(CHARACTERS_HEIGHT)
            .clip(CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp)
            .border(if (selected) 2.dp else 1.dp, if (selected) BookieAccentColors.Orange else colors.outlineVariant, CircleShape)
            .padding(start = 6.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookieAvatar(character.illustration, contentDescription = null, modifier = Modifier.size(28.dp))
        Text(
            stringResource(character.displayName),
            color = if (selected) colors.onBackground else colors.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SheetButton(
    label: String,
    icon: ImageVector,
    filled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val content = if (filled) colors.onPrimary else colors.onBackground
    Row(
        modifier
            .height(54.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(colors.primary) else Modifier.border(1.dp, colors.outlineVariant, shape))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = content, fontSize = 15.sp, lineHeight = 18.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ShareToast(
    message: String,
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        message,
        color = if (dark) BookieColors.Light.text else Color.White,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontWeight = FontWeight.Bold,
        modifier =
            modifier
                .fillMaxWidth()
                .dropShadow(shape, Shadow(26.dp, color = Color.Black.copy(alpha = 0.35f), offset = DpOffset(0.dp, 10.dp)))
                .background(if (dark) BookieAccentColors.Cream else BookieColors.Light.text, shape)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 18.dp, vertical = 15.dp),
    )
}
