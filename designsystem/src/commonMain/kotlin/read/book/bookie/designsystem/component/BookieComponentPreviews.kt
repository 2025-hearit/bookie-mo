package read.book.bookie.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import read.book.bookie.designsystem.foundation.BookieSpacing
import read.book.bookie.designsystem.foundation.BookieTheme

@Preview(name = "Buttons · Light", widthDp = 360, uiMode = 16)
@Preview(name = "Buttons · Dark", widthDp = 360, uiMode = 32)
@Composable
private fun BookieButtonsPreview() {
    BookiePreviewColumn {
        BookieButton("확인", onClick = {}, modifier = Modifier.fillMaxWidth())
        BookieButton(
            "취소",
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            style = BookieButtonStyle.Secondary,
        )
        BookieButton(
            "나중에 하기",
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            style = BookieButtonStyle.Text,
        )
        BookieButton("저장", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
    }
}

@Preview(name = "Search · Light", widthDp = 360, uiMode = 16)
@Preview(name = "Search · Dark", widthDp = 360, uiMode = 32)
@Composable
private fun BookieSearchPreview() {
    var emptyQuery by remember { mutableStateOf("") }
    var filledQuery by remember { mutableStateOf("오만과 편견") }

    BookiePreviewColumn {
        BookieSearchBar(
            emptyQuery,
            { emptyQuery = it },
            placeholder = "책 또는 작가 검색",
            clearLabel = "검색어 지우기",
        )
        BookieSearchBar(
            filledQuery,
            { filledQuery = it },
            placeholder = "책 또는 작가 검색",
            clearLabel = "검색어 지우기",
        )
    }
}

@Preview(name = "Tabs · Light", widthDp = 430, uiMode = 16)
@Preview(name = "Tabs · Dark", widthDp = 430, uiMode = 32)
@Composable
private fun BookieTabsPreview() {
    var selected by remember { mutableStateOf(BookieTab.Home) }
    BookieTheme(darkTheme = isSystemInDarkTheme()) {
        BookieTabBar(
            selected = selected,
            label = { tab ->
                when (tab) {
                    BookieTab.Home -> "홈"
                    BookieTab.Chat -> "대화"
                    BookieTab.Library -> "서재"
                    BookieTab.Bookmark -> "문장"
                }
            },
            onSelect = { selected = it },
        )
    }
}

@Preview(name = "States · Light", widthDp = 360, uiMode = 16)
@Preview(name = "States · Dark", widthDp = 360, uiMode = 32)
@Composable
private fun BookieStatesPreview() {
    BookiePreviewColumn {
        BookieEmptyState("검색 결과가 없어요", "책 제목이나 작가 이름으로 다시 검색해 보세요.")
        BookieEmptyState("대화를 불러오지 못했어요", "잠시 뒤 다시 시도해 주세요.", status = BookieStatus.Error) {
            BookieButton("다시 시도", onClick = {}, style = BookieButtonStyle.Secondary)
        }
        BookieEmptyState("문장을 저장했어요", "문장 탭에서 다시 볼 수 있어요.", status = BookieStatus.Done)
    }
}

@Composable
private fun BookiePreviewColumn(content: @Composable () -> Unit) {
    BookieTheme(darkTheme = isSystemInDarkTheme()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(componentColors.background)
                    .padding(BookieSpacing.Space16),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}
