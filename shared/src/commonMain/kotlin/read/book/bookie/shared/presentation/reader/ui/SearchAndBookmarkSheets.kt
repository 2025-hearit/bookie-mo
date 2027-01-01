package read.book.bookie.shared.presentation.reader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_bookmarks_empty
import bookie.shared.generated.resources.reader_chapter_number
import bookie.shared.generated.resources.reader_close
import bookie.shared.generated.resources.reader_delete
import bookie.shared.generated.resources.reader_search
import bookie.shared.generated.resources.reader_search_count
import bookie.shared.generated.resources.reader_search_count_max
import bookie.shared.generated.resources.reader_search_empty
import bookie.shared.generated.resources.reader_search_hint
import bookie.shared.generated.resources.reader_toc_current
import bookie.shared.generated.resources.reader_toc_done
import read.book.bookie.shared.domain.reader.SavedPosition
import read.book.bookie.shared.presentation.reader.ChapterState
import read.book.bookie.shared.presentation.reader.MAX_SEARCH_HITS
import read.book.bookie.shared.presentation.reader.ReaderBook
import read.book.bookie.shared.presentation.reader.ReaderPalette
import read.book.bookie.shared.presentation.reader.ReadingPosition
import read.book.bookie.shared.presentation.reader.SearchHit
import read.book.bookie.shared.presentation.reader.chapterState
import read.book.bookie.shared.presentation.reader.excerptAt
import read.book.bookie.shared.presentation.reader.search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** 타자를 치는 동안 매번 찾지 않도록 잠시 기다린다. */
private const val SEARCH_DEBOUNCE_MS = 250L

/** 「3장」, 서문이면 장 제목 */
@Composable
private fun ReaderBook.chapterName(index: Int): String {
    val chapter = chapters.getOrNull(index) ?: return ""
    return if (chapter.number > 0) stringResource(Res.string.reader_chapter_number, chapter.number) else chapter.title
}

/** 책 안 검색. 결과를 누르면 [onOpen] 으로 그 위치를 넘긴다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchSheet(
    book: ReaderBook,
    palette: ReaderPalette,
    onOpen: (ReadingPosition) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val hits by produceState<List<SearchHit>?>(null, book, query) {
        if (query.isBlank()) {
            value = null
            return@produceState
        }
        delay(SEARCH_DEBOUNCE_MS)
        value = withContext(Dispatchers.Default) { book.search(query) }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.popupBackground,
        contentColor = palette.text,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text(stringResource(Res.string.reader_search), color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.chipBackground)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ReaderIcons.Search, null, tint = palette.subText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(stringResource(Res.string.reader_search_hint), color = palette.subText, fontSize = 15.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.text, fontSize = 15.sp),
                        cursorBrush = SolidColor(palette.selectionTint),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).clickable { query = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ReaderIcons.Close, stringResource(Res.string.reader_close), tint = palette.subText, modifier = Modifier.size(14.dp))
                    }
                }
            }

            val list = hits
            when {
                list == null -> Unit
                list.isEmpty() ->
                    Text(
                        stringResource(Res.string.reader_search_empty),
                        color = palette.subText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                else -> {
                    Text(
                        if (list.size >= MAX_SEARCH_HITS) {
                            stringResource(Res.string.reader_search_count_max, MAX_SEARCH_HITS)
                        } else {
                            stringResource(Res.string.reader_search_count, list.size)
                        },
                        color = palette.subText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                    )
                    LazyColumn(Modifier.heightIn(max = 460.dp)) {
                        itemsIndexed(list) { _, hit ->
                            SearchHitRow(book.chapterName(hit.position.chapter), hit, palette) { onOpen(hit.position) }
                            HorizontalDivider(color = palette.divider)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHitRow(
    chapterName: String,
    hit: SearchHit,
    palette: ReaderPalette,
    onClick: () -> Unit,
) {
    val text =
        remember(hit, palette) {
            buildAnnotatedString {
                append(hit.snippet.substring(0, hit.matchStart))
                withStyle(SpanStyle(color = palette.highlightTint, fontWeight = FontWeight.SemiBold)) {
                    append(hit.snippet.substring(hit.matchStart, hit.matchEnd))
                }
                append(hit.snippet.substring(hit.matchEnd))
            }
        }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Text(chapterName, color = palette.subText, fontSize = 11.sp)
        Text(text, color = palette.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

/** 설정 시트의 「책갈피」 탭 */
@Composable
internal fun BookmarkList(
    book: ReaderBook,
    bookmarks: List<SavedPosition>,
    palette: ReaderPalette,
    onOpen: (ReadingPosition) -> Unit,
    onRemove: (SavedPosition) -> Unit,
) {
    if (bookmarks.isEmpty()) {
        Text(
            stringResource(Res.string.reader_bookmarks_empty),
            color = palette.subText,
            fontSize = 13.sp,
            modifier = Modifier.padding(vertical = 24.dp),
        )
        return
    }
    // 책 순서대로 보여 준다.
    val sorted = remember(book, bookmarks) { bookmarks.map { it to book.positionOf(it.paragraphId, it.offset) }.sortedBy { it.second } }
    LazyColumn(Modifier.heightIn(max = 420.dp)) {
        itemsIndexed(sorted, key = { _, (mark, _) -> "${mark.paragraphId}:${mark.offset}" }) { _, (mark, position) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(position) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(ReaderIcons.Bookmark, null, tint = palette.highlightTint, modifier = Modifier.padding(top = 2.dp).size(14.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(book.chapterName(position.chapter), color = palette.subText, fontSize = 11.sp)
                    Text(
                        book.excerptAt(mark.paragraphId, mark.offset).orEmpty(),
                        color = palette.text,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Box(
                    Modifier.size(32.dp).clip(CircleShape).clickable { onRemove(mark) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ReaderIcons.Close, stringResource(Res.string.reader_delete), tint = palette.subText, modifier = Modifier.size(14.dp))
                }
            }
            HorizontalDivider(color = palette.divider)
        }
    }
}

/** 설정 시트의 「목차」 탭. 지금 읽는 장을 강조하고, 열면 그 장이 보이게 스크롤한다. */
@Composable
internal fun TableOfContents(
    book: ReaderBook,
    currentChapter: Int,
    palette: ReaderPalette,
    onOpen: (ReadingPosition) -> Unit,
) {
    // 지금 장 위로 두 줄쯤 보이게 한다.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentChapter - 2).coerceAtLeast(0))
    LazyColumn(Modifier.heightIn(max = 420.dp), state = listState) {
        itemsIndexed(book.chapters) { _, chapter ->
            val state = chapterState(chapter.index, currentChapter)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(ReadingPosition(chapter.index)) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 지금 장 표시줄
                Box(
                    Modifier
                        .width(3.dp)
                        .heightIn(min = 32.dp)
                        .background(if (state == ChapterState.Current) palette.selectionTint else Color.Transparent),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    if (chapter.number > 0) {
                        Text(book.chapterName(chapter.index), color = palette.subText, fontSize = 11.sp)
                    }
                    Text(
                        chapter.title,
                        color = if (state == ChapterState.Done) palette.subText else palette.text,
                        fontSize = 14.sp,
                        fontWeight = if (state == ChapterState.Current) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
                when (state) {
                    ChapterState.Current ->
                        Text(stringResource(Res.string.reader_toc_current), color = palette.selectionTint, fontSize = 12.sp)
                    ChapterState.Done ->
                        Text(stringResource(Res.string.reader_toc_done), color = palette.subText, fontSize = 12.sp)
                    ChapterState.Ahead -> Unit
                }
            }
            HorizontalDivider(color = palette.divider)
        }
    }
}
