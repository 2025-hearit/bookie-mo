package read.book.bookie.shared.presentation.reader.ui

import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_bookmark_add
import bookie.shared.generated.resources.reader_bookmark_remove
import bookie.shared.generated.resources.reader_search
import bookie.shared.generated.resources.reader_chapter_number
import bookie.shared.generated.resources.reader_chapter_almost_done
import bookie.shared.generated.resources.reader_chapter_minutes_left
import bookie.shared.generated.resources.reader_progress
import bookie.shared.generated.resources.reader_back
import bookie.shared.generated.resources.reader_characters_empty
import bookie.shared.generated.resources.reader_characters_failed
import bookie.shared.generated.resources.reader_characters_loading
import bookie.shared.generated.resources.reader_close
import bookie.shared.generated.resources.reader_like
import bookie.shared.generated.resources.reader_memo
import bookie.shared.generated.resources.reader_memo_edit
import bookie.shared.generated.resources.reader_next
import bookie.shared.generated.resources.reader_share
import bookie.shared.generated.resources.reader_previous
import bookie.shared.generated.resources.reader_return
import bookie.shared.generated.resources.reader_scene_characters
import bookie.shared.generated.resources.reader_switch_to_dark
import bookie.shared.generated.resources.reader_switch_to_light
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import read.book.bookie.shared.presentation.reader.positionAtFraction
import read.book.bookie.shared.presentation.reader.progressAt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import read.book.bookie.shared.presentation.reader.ReaderBook
import read.book.bookie.shared.presentation.reader.ReaderPalette
import read.book.bookie.shared.presentation.reader.ReadingProgress
import read.book.bookie.shared.domain.book.BookCharacter
import read.book.bookie.shared.presentation.reader.PopupCharacters
import kotlin.math.roundToInt

// 리더 상단/하단 바, 문장 팝업, 설정 시트에서 쓰는 작은 컴포넌트들.

@Composable
internal fun ReaderTopBar(
    title: String,
    author: String,
    palette: ReaderPalette,
    dark: Boolean,
    onBack: (() -> Unit)?,
    /** 지금 화면에 책갈피가 있는지. 페이지마다 바뀌므로 상단 바 안에서 꺼내 읽는다. */
    bookmarked: () -> Boolean,
    onToggleTheme: () -> Unit,
    onBookmark: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 돌아갈 화면이 없으면(지금은 리더가 첫 화면) 뒤로 버튼을 숨긴다
            if (onBack != null) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ReaderIcons.ChevronLeft, stringResource(Res.string.reader_back), tint = palette.text, modifier = Modifier.size(22.dp))
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (author.isNotBlank()) Text(author, color = palette.subText, fontSize = 10.sp)
            }
            TopBarIcon(onClick = onSearch) {
                Icon(ReaderIcons.Search, stringResource(Res.string.reader_search), tint = palette.text, modifier = Modifier.size(20.dp))
            }
            TopBarIcon(onClick = onBookmark) {
                val marked = bookmarked()
                Icon(
                    if (marked) ReaderIcons.Bookmark else ReaderIcons.BookmarkBorder,
                    stringResource(if (marked) Res.string.reader_bookmark_remove else Res.string.reader_bookmark_add),
                    tint = if (marked) palette.highlightTint else palette.text,
                    modifier = Modifier.size(20.dp),
                )
            }
            // 다크 ↔ 라이트 전환: 바꿀 대상 모드의 아이콘을 보여준다 (다크일 때 해, 라이트일 때 달)
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleTheme),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (dark) ReaderIcons.LightMode else ReaderIcons.DarkMode,
                    stringResource(if (dark) Res.string.reader_switch_to_light else Res.string.reader_switch_to_dark),
                    tint = palette.text,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettings),
                contentAlignment = Alignment.Center,
            ) {
                Text("Aa", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        HorizontalDivider(color = palette.divider, thickness = 1.dp)
    }
}

@Composable
private fun TopBarIcon(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** 「3장 · 42%」 와 「이 장 3분 남음」. 진행률을 모르면 빈 문자열. */
@Composable
private fun ReadingProgress.labels(chapterTitle: String, chapterNumber: Int): Pair<String, String> {
    val chapterName = if (chapterNumber > 0) stringResource(Res.string.reader_chapter_number, chapterNumber) else chapterTitle
    val left =
        if (chapterMinutesLeft <= 1) {
            stringResource(Res.string.reader_chapter_almost_done)
        } else {
            stringResource(Res.string.reader_chapter_minutes_left, chapterMinutesLeft)
        }
    return stringResource(Res.string.reader_progress, chapterName, percent) to left
}

/** 하단 바 위 얇은 진행 바와 진행률 문구. 페이지가 바뀔 때 이 부분만 다시 그린다. */
@Composable
private fun ProgressInfo(
    progress: () -> ReadingProgress?,
    book: ReaderBook,
    palette: ReaderPalette,
    pageLabel: String,
    modifier: Modifier = Modifier,
) {
    val value = progress()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(pageLabel, color = palette.text, fontSize = 12.sp, textAlign = TextAlign.Center)
        if (value != null) {
            val chapter = book.chapters.getOrNull(value.chapter)
            val (main, left) = value.labels(chapter?.title.orEmpty(), chapter?.number ?: 0)
            Text(
                "$main · $left",
                color = palette.subText,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * 하단 바 위 진행 바. 좌우로 끌면 [onScrub] 으로 끄는 곳(0~1)을 알리고, 손을 떼면 [onSeek] 으로 그곳으로 간다.
 * 짧게 누르는 것만으로는 옮기지 않는다. 바로 아래 이전/다음 버튼을 누르려다 잘못 옮기지 않게.
 */
@Composable
private fun ProgressScrubber(
    progress: () -> ReadingProgress?,
    scrub: Float?,
    palette: ReaderPalette,
    onScrub: (Float?) -> Unit,
    onSeek: (Float) -> Unit,
) {
    val fraction = scrub ?: ((progress()?.percent ?: 0) / 100f)
    var width by remember { mutableIntStateOf(1) }
    var last by remember { mutableFloatStateOf(0f) }
    val track = if (scrub != null) 4.dp else 2.dp
    // pointerInput(Unit) 은 다시 시작하지 않으므로 최신 콜백을 꺼내 쓴다.
    val currentScrub by rememberUpdatedState(onScrub)
    val currentSeek by rememberUpdatedState(onSeek)
    Box(
        Modifier
            .fillMaxWidth()
            .height(20.dp)
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                fun at(x: Float) = (x / width).coerceIn(0f, 1f).also { last = it }
                detectHorizontalDragGestures(
                    onDragStart = { currentScrub(at(it.x)) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentScrub(at(change.position.x))
                    },
                    onDragEnd = {
                        currentScrub(null)
                        currentSeek(last)
                    },
                    onDragCancel = { currentScrub(null) },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(track).background(palette.divider))
        Box(Modifier.fillMaxWidth(fraction).height(track).background(palette.selectionTint))
        if (scrub != null) {
            val thumb = 14.dp
            Box(
                Modifier
                    .offset(x = with(LocalDensity.current) { (fraction * width).toDp() } - thumb / 2)
                    .size(thumb)
                    .clip(CircleShape)
                    .background(palette.selectionTint),
            )
        }
    }
}

@Composable
internal fun ReaderBottomBar(
    palette: ReaderPalette,
    book: ReaderBook,
    progress: () -> ReadingProgress?,
    pageLabel: String,
    canGoBack: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    /** 진행 바를 끌어 놓은 곳(책 전체의 0~1)으로 간다. */
    onSeek: (Float) -> Unit,
) {
    // 진행 바를 끄는 동안 가리키는 곳. 끄지 않으면 null
    var scrub by remember { mutableStateOf<Float?>(null) }
    Column(Modifier.navigationBarsPadding()) {
        ProgressScrubber(progress, scrub, palette, onScrub = { scrub = it }, onSeek = onSeek)
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = canGoBack, onClick = onPrevious)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .alpha(if (canGoBack) 1f else 0.45f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ReaderIcons.ChevronLeft, null, tint = palette.subText, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text(stringResource(Res.string.reader_previous), color = palette.subText, fontSize = 12.sp)
            }
            val preview = scrub
            if (preview == null) {
                ProgressInfo(progress, book, palette, pageLabel, Modifier.weight(1f))
            } else {
                ScrubPreview(remember(book, preview) { book.progressAt(book.positionAtFraction(preview)) }, book, palette, Modifier.weight(1f))
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onNext)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.reader_next), color = palette.text, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
                Icon(ReaderIcons.ArrowForward, null, tint = palette.text, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** 진행 바를 끄는 동안: 「3장 · 42%」 와 그 장 제목 */
@Composable
private fun ScrubPreview(
    target: ReadingProgress,
    book: ReaderBook,
    palette: ReaderPalette,
    modifier: Modifier = Modifier,
) {
    val chapter = book.chapters.getOrNull(target.chapter)
    val (main, _) = target.labels(chapter?.title.orEmpty(), chapter?.number ?: 0)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(main, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(
            chapter?.title.orEmpty(),
            color = palette.subText,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 멀리 이동한 뒤 화면 아래에 뜨는 「읽던 곳으로 · 2장 · 15%」. 누르면 돌아가고, X 로 닫는다.
 */
@Composable
internal fun ReturnPill(
    target: ReadingProgress,
    book: ReaderBook,
    palette: ReaderPalette,
    onReturn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chapter = book.chapters.getOrNull(target.chapter)
    val (main, _) = target.labels(chapter?.title.orEmpty(), chapter?.number ?: 0)
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .padding(bottom = 12.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(palette.popupBackground)
            .border(1.dp, palette.popupBorder, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .clickable(onClick = onReturn)
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(ReaderIcons.ChevronLeft, null, tint = palette.selectionTint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.reader_return), color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(6.dp))
            Text(main, color = palette.subText, fontSize = 12.sp)
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ReaderIcons.Close, stringResource(Res.string.reader_close), tint = palette.subText, modifier = Modifier.size(12.dp))
        }
    }
}

/** 문단 위(공간이 없으면 아래)에 팝업을 배치한다. 팝업 밖 터치는 아래 리더로 그대로 전달된다. */
@Composable
internal fun PopupLayer(
    anchorTop: Float,
    anchorBottom: Float,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val gap = 8.dp.roundToPx()
        var y = (anchorTop - placeable.height - gap).roundToInt()
        if (y < gap) {
            y = (anchorBottom + gap).roundToInt()
                .coerceAtMost(constraints.maxHeight - placeable.height - gap)
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place((constraints.maxWidth - placeable.width) / 2, y.coerceAtLeast(0))
        }
    }
}

@Composable
internal fun SentencePopup(
    palette: ReaderPalette,
    characters: PopupCharacters,
    liked: Boolean,
    memo: String?,
    onCharacter: (BookCharacter) -> Unit,
    onLike: () -> Unit,
    onMemo: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    val hasMemo = !memo.isNullOrBlank()
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .clip(shape)
            .background(palette.popupBackground)
            .border(1.dp, palette.popupBorder, shape)
            // 팝업 빈 영역 터치가 아래 리더로 새지 않도록
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ReaderIcons.ChatBubble, null, tint = palette.subText, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(Res.string.reader_scene_characters), color = palette.subText, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ReaderIcons.Close, stringResource(Res.string.reader_close), tint = palette.subText, modifier = Modifier.size(14.dp))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val list = (characters as? PopupCharacters.Loaded)?.list.orEmpty()
            list.take(2).forEach { character ->
                CharacterChip(character, palette, Modifier.weight(1f)) { onCharacter(character) }
            }
            if (list.isEmpty()) {
                Text(
                    when (characters) {
                        PopupCharacters.Loading -> stringResource(Res.string.reader_characters_loading)
                        PopupCharacters.Failed -> stringResource(Res.string.reader_characters_failed)
                        is PopupCharacters.Loaded -> stringResource(Res.string.reader_characters_empty)
                    },
                    color = palette.subText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 13.dp),
                )
            }
        }
        // 메모가 있으면 팝업 안에서 바로 보여준다
        if (hasMemo) {
            Box(Modifier.padding(top = 8.dp, end = 4.dp)) {
                MemoPreview(palette, memo.orEmpty(), onClick = onMemo)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            PopupAction(
                icon = if (liked) ReaderIcons.Favorite else ReaderIcons.FavoriteBorder,
                label = stringResource(Res.string.reader_like),
                tint = if (liked) palette.highlightTint else palette.text,
                textColor = palette.text,
                onClick = onLike,
            )
            Spacer(Modifier.width(20.dp))
            PopupAction(
                icon = ReaderIcons.Edit,
                label = stringResource(if (hasMemo) Res.string.reader_memo_edit else Res.string.reader_memo),
                tint = if (hasMemo) palette.highlightTint else palette.text,
                textColor = palette.text,
                onClick = onMemo,
            )
            Spacer(Modifier.width(20.dp))
            PopupAction(
                icon = ReaderIcons.Share,
                label = stringResource(Res.string.reader_share),
                tint = palette.text,
                textColor = palette.text,
                onClick = onShare,
            )
        }
    }
}

/** 서버가 주는 인물 그림을 붙이기 전까지 쓰는 바탕색 */
private val AVATAR_COLORS = listOf(0xFFCFDCCB, 0xFFDCCFC2, 0xFFC9D2E3, 0xFFF2D3C2, 0xFFCFC6E6)

@Composable
private fun CharacterChip(
    character: BookCharacter,
    palette: ReaderPalette,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.chipBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(AVATAR_COLORS[character.id.hashCode().mod(AVATAR_COLORS.size)])),
            contentAlignment = Alignment.Center,
        ) {
            Text(character.name.take(1), color = Color(0xFF2B2E33), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            character.name,
            color = palette.text,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(ReaderIcons.ArrowForward, null, tint = palette.subText, modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun PopupAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = textColor, fontSize = 11.sp)
    }
}

@Composable
internal fun SettingLabel(text: String, palette: ReaderPalette) {
    Text(text, color = palette.subText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
}

@Composable
internal fun ThemeChip(label: String, selected: Boolean, palette: ReaderPalette, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.text else palette.chipBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (selected) palette.background else palette.text, fontSize = 13.sp)
    }
}
