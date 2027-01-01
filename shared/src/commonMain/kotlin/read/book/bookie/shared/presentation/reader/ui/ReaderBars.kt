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
import bookie.shared.generated.resources.reader_next
import bookie.shared.generated.resources.reader_previous
import bookie.shared.generated.resources.reader_switch_to_dark
import bookie.shared.generated.resources.reader_switch_to_light
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import read.book.bookie.shared.presentation.reader.ReaderBook
import read.book.bookie.shared.presentation.reader.ReaderPalette
import read.book.bookie.shared.presentation.reader.ReadingProgress

// 리더 상단 바와 하단 바(진행률 표시 포함).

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

@Composable
private fun ProgressLine(
    progress: () -> ReadingProgress?,
    palette: ReaderPalette,
) {
    val fraction = (progress()?.percent ?: 0) / 100f
    Box(Modifier.fillMaxWidth().height(2.dp).background(palette.divider)) {
        Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(palette.selectionTint))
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
) {
    Column(Modifier.navigationBarsPadding()) {
        ProgressLine(progress, palette)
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
            ProgressInfo(progress, book, palette, pageLabel, Modifier.weight(1f))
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
