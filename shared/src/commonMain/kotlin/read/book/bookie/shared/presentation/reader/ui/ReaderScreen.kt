package read.book.bookie.shared.presentation.reader.ui

import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_tab_bookmarks
import bookie.shared.generated.resources.reader_filter_all
import bookie.shared.generated.resources.reader_annotations_filter_empty
import bookie.shared.generated.resources.reader_like
import bookie.shared.generated.resources.reader_memo
import bookie.shared.generated.resources.reader_annotations_empty
import bookie.shared.generated.resources.reader_delete
import bookie.shared.generated.resources.reader_font_size
import bookie.shared.generated.resources.reader_line_height
import bookie.shared.generated.resources.reader_memo_view
import bookie.shared.generated.resources.reader_scroll_mode
import bookie.shared.generated.resources.reader_share_failed
import bookie.shared.generated.resources.reader_share_save_failed
import bookie.shared.generated.resources.reader_share_save_unavailable
import bookie.shared.generated.resources.reader_share_saved
import bookie.shared.generated.resources.reader_tab_contents
import bookie.shared.generated.resources.reader_tab_my_sentences
import bookie.shared.generated.resources.reader_tab_view_settings
import bookie.shared.generated.resources.reader_theme
import bookie.shared.generated.resources.reader_theme_dark
import bookie.shared.generated.resources.reader_theme_light
import bookie.shared.generated.resources.reader_character_chat_unavailable
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import read.book.bookie.shared.presentation.reader.Annotation
import read.book.bookie.shared.presentation.reader.PopupState
import read.book.bookie.shared.presentation.reader.ReaderPalette
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.presentation.reader.ReaderEffect
import read.book.bookie.shared.presentation.reader.ReaderIntent
import read.book.bookie.shared.presentation.reader.ShareResult
import read.book.bookie.shared.presentation.reader.ShareState
import read.book.bookie.shared.presentation.reader.share.ShareSheet
import kotlinx.coroutines.flow.Flow
import read.book.bookie.shared.presentation.reader.ReadingPosition
import read.book.bookie.shared.presentation.reader.ReaderBlock
import read.book.bookie.shared.presentation.reader.ReaderBook
import read.book.bookie.shared.presentation.reader.ReadingProgress
import read.book.bookie.shared.presentation.reader.isWithin
import read.book.bookie.shared.presentation.reader.AnnotationFilter
import read.book.bookie.shared.presentation.reader.inBookOrder
import read.book.bookie.shared.domain.reader.SavedPosition
import read.book.bookie.shared.presentation.reader.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val PAGE_H_PADDING = 28.dp

/** 페이지/스크롤 모드가 하단 바 · 목차 이동에 쓰는 동작을 등록하는 곳. */
@Stable
private class ReaderNavigator {
    var label by mutableStateOf("")
    var canGoBack by mutableStateOf(false)

    /** 지금 화면이 덮는 범위: 시작부터 다음 페이지(또는 다음 블록) 시작 전까지. 끝이면 null */
    var range by mutableStateOf<Pair<ReadingPosition, ReadingPosition?>>(ReadingPosition() to null)
    var previous: () -> Unit = {}
    var next: () -> Unit = {}
    var goTo: (ReadingPosition) -> Unit = {}
}

/** 블록 하나를 그리는 데 필요한 공통 값 */
private class BlockEnv(
    val book: ReaderBook,
    val metrics: ReaderMetrics,
    val palette: ReaderPalette,
    val annotations: List<Annotation>,
    val popup: PopupState?,
    val readerTop: () -> Float,
    val onLongPress: (paragraph: ReaderBlock.Paragraph, top: Float, bottom: Float) -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
internal fun ReaderScreen(
    book: ReaderBook,
    settings: ReaderSettings,
    annotations: List<Annotation>,
    popup: PopupState?,
    bookmarks: List<SavedPosition>,
    share: ShareState?,
    /** 지금 읽는 위치. 페이지를 다시 나눌 때만 읽으므로 상태로 받지 않는다. */
    currentPosition: () -> ReadingPosition,
    /** 하단 바만 읽는다. 페이지마다 바뀌므로 화면 전체를 다시 그리지 않게 꺼내 읽는다. */
    progress: () -> ReadingProgress?,
    effects: Flow<ReaderEffect>,
    onIntent: (ReaderIntent) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val palette = ReaderPalette.of(settings.dark)
    val density = LocalDensity.current
    // Android 의 Toast 대신 두 플랫폼에서 같이 쓸 수 있는 Snackbar 로 안내한다.
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is ReaderEffect.CharacterChatUnavailable -> {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(getString(Res.string.reader_character_chat_unavailable, effect.name))
                }

                is ReaderEffect.ShareReported -> {
                    val message =
                        when (effect.result) {
                            ShareResult.Saved -> Res.string.reader_share_saved
                            ShareResult.SaveUnavailable -> Res.string.reader_share_save_unavailable
                            ShareResult.SaveFailed -> Res.string.reader_share_save_failed
                            ShareResult.Failed -> Res.string.reader_share_failed
                        }
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(getString(message))
                }
            }
        }
    }

    val navigator = remember { ReaderNavigator() }
    var showSettings by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    val goTo: (ReadingPosition) -> Unit = { position ->
        showSettings = false
        showSearch = false
        onIntent(ReaderIntent.DismissPopup)
        navigator.goTo(position)
    }
    var memoTarget by remember { mutableStateOf<PopupState?>(null) }
    var readerTop by remember { mutableFloatStateOf(0f) }

    val metrics = remember(settings.fontScale, settings.lineHeight, density) {
        val baseSp = 17f * settings.fontScale
        ReaderMetrics(
            baseSp = baseSp,
            emPx = with(density) { baseSp.sp.toPx() },
            density = density.density,
            defaultLineHeight = settings.lineHeight,
        )
    }

    val env = BlockEnv(
        book = book,
        metrics = metrics,
        palette = palette,
        annotations = annotations,
        popup = popup,
        readerTop = { readerTop },
        onLongPress = { paragraph, top, bottom ->
            onIntent(
                ReaderIntent.OpenPopup(
                    PopupState(
                        paragraphId = paragraph.paragraphId,
                        sentenceId = paragraph.sentences.first().id,
                        text = paragraph.text.normalized(),
                        anchorTop = top,
                        anchorBottom = bottom,
                    ),
                ),
            )
        },
        onDismiss = { onIntent(ReaderIntent.DismissPopup) },
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        ReaderTopBar(
            title = book.title,
            author = book.author,
            palette = palette,
            dark = settings.dark,
            onBack = onBack,
            bookmarked = {
                val (start, end) = navigator.range
                bookmarks.any { book.positionOf(it.paragraphId, it.offset).isWithin(start, end) }
            },
            onToggleTheme = { onIntent(ReaderIntent.ToggleTheme) },
            onBookmark = {
                val (start, end) = navigator.range
                onIntent(ReaderIntent.ToggleBookmark(start, end))
            },
            onSearch = {
                onIntent(ReaderIntent.DismissPopup)
                showSearch = true
            },
            onSettings = { showSettings = true },
        )

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { readerTop = it.positionInRoot().y }
        ) {
            if (settings.scroll) {
                ScrollReader(env, navigator, currentPosition, onIntent)
            } else {
                PagedReader(env, navigator, currentPosition, onIntent)
            }

            popup?.let { p ->
                val annotation = annotations.firstOrNull { it.paragraphId == p.paragraphId }
                PopupLayer(anchorTop = p.anchorTop, anchorBottom = p.anchorBottom) {
                    SentencePopup(
                        palette = palette,
                        characters = p.characters,
                        liked = annotation?.liked == true,
                        memo = annotation?.memo,
                        onCharacter = { onIntent(ReaderIntent.SelectCharacter(it)) },
                        onLike = { onIntent(ReaderIntent.ToggleLike(p.paragraphId, p.text)) },
                        onMemo = { memoTarget = p },
                        onShare = { onIntent(ReaderIntent.OpenShare(p)) },
                        onClose = { onIntent(ReaderIntent.DismissPopup) },
                    )
                }
            }

            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }

        ReaderBottomBar(
            palette = palette,
            book = book,
            progress = progress,
            pageLabel = navigator.label,
            canGoBack = navigator.canGoBack,
            onPrevious = { navigator.previous() },
            onNext = { navigator.next() },
        )
    }

    if (showSettings) {
        CustomSettingsSheet(
            book = book,
            settings = settings,
            annotations = annotations,
            bookmarks = bookmarks,
            currentChapter = currentPosition().chapter,
            palette = palette,
            onChange = { onIntent(ReaderIntent.ChangeSettings(it)) },
            onOpen = goTo,
            onDeleteAnnotation = { onIntent(ReaderIntent.DeleteAnnotation(it.id)) },
            onRemoveBookmark = { onIntent(ReaderIntent.RemoveBookmark(it)) },
            onDismiss = { showSettings = false },
        )
    }

    if (showSearch) {
        SearchSheet(book = book, palette = palette, onOpen = goTo, onDismiss = { showSearch = false })
    }

    share?.let {
        ShareSheet(
            share = it,
            palette = palette,
            onStyle = { style -> onIntent(ReaderIntent.ChangeShareStyle(style)) },
            onResult = { result -> onIntent(ReaderIntent.ReportShareResult(result)) },
            onDismiss = { onIntent(ReaderIntent.DismissShare) },
        )
    }

    memoTarget?.let { target ->
        val existing = annotations.firstOrNull { it.paragraphId == target.paragraphId }?.memo.orEmpty()
        MemoSheet(
            palette = palette,
            initial = existing,
            quote = target.text,
            onSave = { memo ->
                onIntent(ReaderIntent.SaveMemo(target.paragraphId, target.text, memo))
                memoTarget = null
            },
            onDelete = if (existing.isBlank()) null else {
                {
                    onIntent(ReaderIntent.SaveMemo(target.paragraphId, target.text, ""))
                    memoTarget = null
                }
            },
            onDismiss = { memoTarget = null },
        )
    }
}

// ───────────────────────────── 페이지 모드 ─────────────────────────────

@Composable
private fun PagedReader(
    env: BlockEnv,
    navigator: ReaderNavigator,
    currentPosition: () -> ReadingPosition,
    onIntent: (ReaderIntent) -> Unit,
) {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // 가로 화면이면 위/아래 여백을 줄인다 (원본은 화면 크기로 판단, 여기서는 리더 영역 크기로 판단)
        val landscape = maxWidth > maxHeight
        val vPadding = if (landscape) 16.dp else 24.dp
        val density = LocalDensity.current
        val pageWidth = constraints.maxWidth - with(density) { (PAGE_H_PADDING * 2).roundToPx() }
        val pageHeight = constraints.maxHeight - with(density) { (vPadding * 2).roundToPx() }

        val pages by produceState<List<Page>?>(null, env.book, env.metrics, pageWidth, pageHeight) {
            value = withContext(Dispatchers.Default) {
                Paginator.paginate(env.book, measurer, pageWidth, pageHeight, env.metrics)
            }
        }

        val list = pages
        if (list == null || list.isEmpty()) {
            CircularProgressIndicator(color = env.palette.subText, modifier = Modifier.align(Alignment.Center))
            return@BoxWithConstraints
        }

        key(list) {
            val pagerState = rememberPagerState(initialPage = list.indexOf(currentPosition())) { list.size }

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }.drop(1).collect { onIntent(ReaderIntent.MovePosition(list[it].position)) }
            }
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.isScrollInProgress }.filter { it }.collect { onIntent(ReaderIntent.DismissPopup) }
            }

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }.collect { env.reportVisible(onIntent, list[it].items.map { i -> i.chapter to i.block }) }
            }

            val current = pagerState.currentPage
            SideEffect {
                navigator.label = "${current + 1} / ${list.size}"
                navigator.canGoBack = current > 0
                navigator.range = list[current].position to list.getOrNull(current + 1)?.position
                navigator.previous = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } }
                navigator.next = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(list.lastIndex)) } }
                navigator.goTo = { position ->
                    onIntent(ReaderIntent.MovePosition(position))
                    scope.launch { pagerState.scrollToPage(list.indexOf(position)) }
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { index ->
                val page = list[index]
                Column(
                    Modifier
                        .fillMaxSize()
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onIntent(ReaderIntent.DismissPopup) }
                        .edgeTapToTurn(
                            enabled = env.popup == null,
                            onPrevious = { navigator.previous() },
                            onNext = { navigator.next() },
                        )
                        .padding(vertical = vPadding)
                ) {
                    page.items.forEach { item ->
                        if (item.gapPx > 0f) Spacer(Modifier.height(item.gapPx.toDp(env.metrics)))
                        BlockView(env, item.chapter, item.block, item.start, item.end)
                    }
                }
            }
        }
    }
}

// ───────────────────────────── 스크롤 모드 ─────────────────────────────

@Composable
private fun ScrollReader(
    env: BlockEnv,
    navigator: ReaderNavigator,
    currentPosition: () -> ReadingPosition,
    onIntent: (ReaderIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val entries = remember(env.book) {
        env.book.chapters.flatMap { ch -> ch.blocks.indices.map { ReadingPosition(ch.index, it) } }
    }
    fun indexOf(position: ReadingPosition) =
        entries.indexOfLast { it <= position.copy(offset = 0) }.coerceAtLeast(0)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = indexOf(currentPosition()))

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.drop(1).collect { i ->
            entries.getOrNull(i)?.let { onIntent(ReaderIntent.MovePosition(it)) }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.filter { it }.collect { onIntent(ReaderIntent.DismissPopup) }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.map { it.index } }
            .filter { it.isNotEmpty() }
            .collect { visible -> env.reportVisible(onIntent, visible.mapNotNull(entries::getOrNull).map { it.chapter to it.block }) }
    }

    val currentChapter = entries.getOrNull(listState.firstVisibleItemIndex)?.chapter ?: 0
    SideEffect {
        navigator.label = "${currentChapter + 1} / ${env.book.chapters.size}"
        val first = listState.firstVisibleItemIndex
        navigator.range = (entries.getOrNull(first) ?: ReadingPosition()) to entries.getOrNull(first + 1)
        navigator.canGoBack = listState.firstVisibleItemIndex > 0
        val chapterStart = { chapter: Int -> entries.indexOfFirst { it.chapter == chapter }.coerceAtLeast(0) }
        navigator.previous = {
            val first = entries.getOrNull(listState.firstVisibleItemIndex) ?: ReadingPosition()
            // 챕터 중간이면 그 챕터 처음으로, 이미 처음이면 이전 챕터로
            val target = if (first.block > 0) first.chapter else (first.chapter - 1).coerceAtLeast(0)
            scope.launch { listState.animateScrollToItem(chapterStart(target)) }
        }
        navigator.next = {
            val first = entries.getOrNull(listState.firstVisibleItemIndex) ?: ReadingPosition()
            if (first.chapter + 1 < env.book.chapters.size) {
                scope.launch { listState.animateScrollToItem(chapterStart(first.chapter + 1)) }
            }
        }
        navigator.goTo = { position ->
            onIntent(ReaderIntent.MovePosition(position))
            scope.launch { listState.scrollToItem(indexOf(position)) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null) { onIntent(ReaderIntent.DismissPopup) },
        contentPadding = PaddingValues(vertical = 24.dp),
    ) {
        itemsIndexed(entries, key = { _, p -> "${p.chapter}-${p.block}" }) { i, p ->
            val blocks = env.book.chapters[p.chapter].blocks
            if (p.block == 0 && i > 0) {
                // 챕터 경계
                HorizontalDivider(
                    color = env.palette.divider,
                    modifier = Modifier.padding(horizontal = PAGE_H_PADDING, vertical = 40.dp),
                )
            } else {
                val gap = gapPx(blocks.getOrNull(p.block - 1), blocks[p.block], env.metrics)
                if (gap > 0f) Spacer(Modifier.height(gap.toDp(env.metrics)))
            }
            BlockView(env, p.chapter, p.block, 0, Int.MAX_VALUE)
        }
    }
}

// ───────────────────────────── 블록 렌더링 ─────────────────────────────

/** 블록 하나(또는 페이지에 걸친 조각)를 그린다. 꾹 누르기는 본문 문단에서만 된다. */
@Composable
private fun BlockView(env: BlockEnv, chapter: Int, blockIndex: Int, start: Int, end: Int) {
    val block = env.book.chapters[chapter].blocks[blockIndex]
    val paragraph = block as? ReaderBlock.Paragraph
    // 페이지 좌우 여백(gutter) + 블록 좌우 여백. gutter 는 메모 표시 자리로도 쓴다.
    val sidePadding = Modifier.padding(
        horizontal = PAGE_H_PADDING + (block.style.marginHorizontal * env.metrics.emPx).toDp(env.metrics),
    )

    val annotation = paragraph?.let { p -> env.annotations.firstOrNull { it.paragraphId == p.paragraphId } }
    val selected = paragraph != null && env.popup?.paragraphId == paragraph.paragraphId
    val slice = remember(block, start, end) { AnnotatedString(block.text).slice(start, end) }
    val hasMemo = !annotation?.memo.isNullOrBlank()
    val decorated = remember(slice, annotation, selected, env.palette) {
        decorate(slice, env.palette, liked = annotation?.liked == true, selected = selected)
    }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val haptic = LocalHapticFeedback.current
    val openPopup: () -> Unit = {
        val c = coordinates
        if (paragraph != null && c != null) {
            val top = c.positionInRoot().y - env.readerTop()
            env.onLongPress(paragraph, top, top + c.size.height)
        }
    }
    Box(Modifier.fillMaxWidth()) {
        Text(
            text = decorated,
            style = block.textStyle(env.metrics, env.palette.text),
            onTextLayout = { layout = it },
            modifier = Modifier
                .fillMaxWidth()
                .then(sidePadding)
                // 메모가 있는 문단: 줄마다 강조색 점선 밑줄
                .drawBehind {
                    val l = layout
                    if (hasMemo && l != null) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                        for (line in 0 until l.lineCount) {
                            val y = l.getLineBaseline(line) + 4.dp.toPx()
                            drawLine(
                                color = env.palette.highlightTint,
                                start = Offset(l.getLineLeft(line), y),
                                end = Offset(l.getLineRight(line), y),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = dash,
                            )
                        }
                    }
                }
                .onGloballyPositioned { coordinates = it }
                // 한 번 탭 = 팝업 닫기, 꾹 누르기 = 이 문단 팝업 열기
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = env.onDismiss,
                    onLongClick = if (paragraph == null) null else {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            openPopup()
                        }
                    },
                ),
        )
        // 메모 표시: 문단 첫 줄 오른쪽 여백에 작은 메모 배지. 누르면 메모가 담긴 팝업이 열린다.
        val l = layout
        if (hasMemo && start == 0 && l != null && l.lineCount > 0) {
            val lineCenterPx = (l.getLineTop(0) + l.getLineBottom(0)) / 2f
            val badge = 22.dp
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .width(PAGE_H_PADDING)
                    .offset(y = lineCenterPx.toDp(env.metrics) - badge / 2),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(badge)
                        .clip(CircleShape)
                        .background(env.palette.highlightTint.copy(alpha = 0.18f))
                        .clickable { openPopup() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ReaderIcons.Edit, stringResource(Res.string.reader_memo_view), tint = env.palette.highlightTint, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

/** 화면에 보이는 블록(장, 블록 순서) 가운데 본문 문단의 처음과 끝을 알린다. */
private fun BlockEnv.reportVisible(onIntent: (ReaderIntent) -> Unit, blocks: List<Pair<Int, Int>>) {
    val ids = blocks.mapNotNull { (chapter, block) -> book.chapters[chapter].blocks[block].paragraphId }
    if (ids.isNotEmpty()) onIntent(ReaderIntent.ChangeVisibleParagraphs(ids.first(), ids.last()))
}

/** 페이지 경계에서 잘린 범위. 끝의 줄바꿈은 빈 줄이 생기지 않게 제거한다. */
private fun AnnotatedString.slice(start: Int, end: Int): AnnotatedString {
    val s = start.coerceIn(0, length)
    var e = end.coerceIn(s, length)
    while (e > s && (this[e - 1] == '\n' || this[e - 1] == ' ')) e--
    return if (s == 0 && e == length) this else subSequence(s, e)
}

/** 좋아요(하이라이트) / 선택(배경+밑줄) 표시. 메모는 BlockView 에서 점선 밑줄 + 배지로 그린다. */
private fun decorate(text: AnnotatedString, palette: ReaderPalette, liked: Boolean, selected: Boolean): AnnotatedString {
    if (!liked && !selected) return text
    return buildAnnotatedString {
        append(text)
        if (liked) addStyle(SpanStyle(background = palette.highlightTint.copy(alpha = 0.28f)), 0, text.length)
        if (selected) {
            addStyle(
                SpanStyle(background = palette.selectionTint.copy(alpha = 0.28f), textDecoration = TextDecoration.Underline),
                0,
                text.length,
            )
        }
    }
}

private fun Float.toDp(metrics: ReaderMetrics): Dp = (this / metrics.density).dp

private fun String.normalized() = trim().replace(Regex("\\s+"), " ")

// ───────────────────────────── 설정 / 목차 / 내 문장 시트 ─────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomSettingsSheet(
    book: ReaderBook,
    settings: ReaderSettings,
    annotations: List<Annotation>,
    bookmarks: List<SavedPosition>,
    /** 목차에서 강조할 지금 장 */
    currentChapter: Int,
    palette: ReaderPalette,
    onChange: (ReaderSettings) -> Unit,
    onOpen: (ReadingPosition) -> Unit,
    onDeleteAnnotation: (Annotation) -> Unit,
    onRemoveBookmark: (SavedPosition) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableStateOf(0) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.popupBackground, contentColor = palette.text) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                listOf(
                    stringResource(Res.string.reader_tab_view_settings),
                    stringResource(Res.string.reader_tab_contents),
                    stringResource(Res.string.reader_tab_my_sentences, annotations.size),
                    stringResource(Res.string.reader_tab_bookmarks, bookmarks.size),
                ).forEachIndexed { i, label ->
                    Text(
                        label,
                        color = if (tab == i) palette.text else palette.subText,
                        fontSize = 15.sp,
                        fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clickable { tab = i }
                            .padding(vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            when (tab) {
                0 -> {
                    val sliderColors = SliderDefaults.colors(
                        thumbColor = palette.text,
                        activeTrackColor = palette.text,
                        inactiveTrackColor = palette.divider,
                    )
                    SettingLabel(stringResource(Res.string.reader_font_size, (settings.fontScale * 100).roundToInt()), palette)
                    Slider(
                        value = settings.fontScale,
                        onValueChange = { onChange(settings.copy(fontScale = (it * 10).roundToInt() / 10f)) },
                        valueRange = 0.8f..1.6f,
                        steps = 7,
                        colors = sliderColors,
                    )
                    SettingLabel(stringResource(Res.string.reader_line_height, settings.lineHeight.oneDecimal()), palette)
                    Slider(
                        value = settings.lineHeight,
                        onValueChange = { onChange(settings.copy(lineHeight = (it * 10).roundToInt() / 10f)) },
                        valueRange = 1.4f..2.0f,
                        steps = 5,
                        colors = sliderColors,
                    )
                    SettingLabel(stringResource(Res.string.reader_theme), palette)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        ThemeChip(stringResource(Res.string.reader_theme_dark), settings.dark, palette) { onChange(settings.copy(dark = true)) }
                        ThemeChip(stringResource(Res.string.reader_theme_light), !settings.dark, palette) { onChange(settings.copy(dark = false)) }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.reader_scroll_mode), color = palette.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.scroll,
                            onCheckedChange = { onChange(settings.copy(scroll = it)) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = palette.selectionTint,
                                uncheckedTrackColor = palette.chipBackground,
                            ),
                        )
                    }
                }

                1 -> TableOfContents(book, currentChapter, palette, onOpen)

                2 -> if (annotations.isEmpty()) {
                    Text(
                        stringResource(Res.string.reader_annotations_empty),
                        color = palette.subText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    var filter by rememberSaveable { mutableStateOf(AnnotationFilter.All) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                        AnnotationFilter.entries.forEach { f ->
                            val label =
                                when (f) {
                                    AnnotationFilter.All -> Res.string.reader_filter_all
                                    AnnotationFilter.Liked -> Res.string.reader_like
                                    AnnotationFilter.Memo -> Res.string.reader_memo
                                }
                            ThemeChip(stringResource(label), filter == f, palette) { filter = f }
                        }
                    }
                    val rows = remember(annotations, book, filter) { annotations.inBookOrder(book, filter) }
                    if (rows.isEmpty()) {
                        Text(
                            stringResource(Res.string.reader_annotations_filter_empty),
                            color = palette.subText,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        itemsIndexed(rows, key = { _, (a, _) -> a.id }) { _, (a, position) ->
                            AnnotationRow(
                                annotation = a,
                                chapterTitle = book.chapters[position.chapter].title,
                                palette = palette,
                                onClick = { onOpen(position) },
                                onDelete = { onDeleteAnnotation(a) },
                            )
                            HorizontalDivider(color = palette.divider)
                        }
                    }
                }

                else -> BookmarkList(book, bookmarks, palette, onOpen, onRemoveBookmark)
            }
        }
    }
}

@Composable
private fun AnnotationRow(
    annotation: Annotation,
    chapterTitle: String,
    palette: ReaderPalette,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (annotation.liked) {
                    Icon(ReaderIcons.Favorite, null, tint = palette.highlightTint, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(chapterTitle, color = palette.subText, fontSize = 11.sp)
            }
            Text(
                annotation.text,
                color = palette.text,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            annotation.memo?.let {
                Text("✎ $it", color = palette.highlightTint, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ReaderIcons.Close, stringResource(Res.string.reader_delete), tint = palette.subText, modifier = Modifier.size(14.dp))
        }
    }
}

/** `String.format("%.1f")` 는 JVM 전용이라 직접 소수 첫째 자리까지 만든다. 예) 1.9f → "1.9" */
private fun Float.oneDecimal(): String {
    val tenths = (this * 10).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}

/** 페이지 너비에서 왼쪽·오른쪽 탭 영역이 차지하는 비율 */
private const val EDGE_TAP_FRACTION = 0.25f

/**
 * 페이지 왼쪽·오른쪽 가장자리를 짧게 누르면 이전·다음 페이지로 간다.
 * 이벤트를 보기만 하고 소비하지 않아서 문단 탭(팝업 닫기), 꾹 누르기, 넘기기 스와이프는 그대로 동작한다.
 * 오른쪽 여백(gutter)은 메모 배지 자리라서 탭 영역에서 뺀다.
 */
private fun Modifier.edgeTapToTurn(
    enabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
): Modifier =
    pointerInput(enabled) {
        if (!enabled) return@pointerInput
        val gutter = PAGE_H_PADDING.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // 꾹 누르기 시간 안에, 손가락이 거의 움직이지 않고 떼면 탭이다.
            val tapped =
                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var result: Boolean? = null
                    while (result == null) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        result =
                            when {
                                change == null -> false
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop -> false
                                !change.pressed -> true
                                else -> null
                            }
                    }
                    result
                } ?: false
            if (!tapped) return@awaitEachGesture
            val x = down.position.x
            val width = size.width
            when {
                x < width * EDGE_TAP_FRACTION -> onPrevious()
                x > width * (1 - EDGE_TAP_FRACTION) && x < width - gutter -> onNext()
            }
        }
    }

@Composable
private fun SettingLabel(text: String, palette: ReaderPalette) {
    Text(text, color = palette.subText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun ThemeChip(label: String, selected: Boolean, palette: ReaderPalette, onClick: () -> Unit) {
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
