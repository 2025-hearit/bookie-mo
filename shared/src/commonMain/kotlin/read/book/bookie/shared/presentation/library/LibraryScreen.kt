package read.book.bookie.shared.presentation.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_unread_dot
import bookie.shared.generated.resources.home_search
import bookie.shared.generated.resources.library_finished_count
import bookie.shared.generated.resources.library_reading_count
import bookie.shared.generated.resources.library_saved_count
import bookie.shared.generated.resources.library_search_close
import bookie.shared.generated.resources.library_search_dark
import bookie.shared.generated.resources.library_search_empty
import bookie.shared.generated.resources.library_search_hint
import bookie.shared.generated.resources.library_search_light
import bookie.shared.generated.resources.library_title
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.foundation.BookieTypography
import read.book.bookie.shared.presentation.common.BookieHeader
import read.book.bookie.shared.presentation.common.BookieTabBar
import read.book.bookie.shared.presentation.common.BookieTabPage

@Composable
internal fun LibraryScreen(
    darkTheme: Boolean,
    onHome: () -> Unit,
    onConversations: () -> Unit,
    onSentences: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var requestSearchFocus by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    BookieTypography { brandFont ->
        Column(
            modifier = Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .widthIn(max = 430.dp)
                    .fillMaxWidth()
                    .padding(top = (48.dp - topInset).coerceAtLeast(4.dp)),
            ) {
                BookieHeader(
                    darkTheme = darkTheme,
                    brandFont = brandFont,
                    searchIcon = if (darkTheme) Res.drawable.library_search_dark else Res.drawable.library_search_light,
                    searchLabel = stringResource(if (searchOpen) Res.string.library_search_close else Res.string.home_search),
                    onSearch = {
                        if (searchOpen) {
                            focusManager.clearFocus()
                            query = ""
                        }
                        searchOpen = !searchOpen
                        requestSearchFocus = searchOpen
                    },
                )
                if (searchOpen) {
                    val focusRequester = remember { FocusRequester() }
                    LibrarySearchField(
                        query = query,
                        onQueryChange = { query = it },
                        modifier = Modifier.focusRequester(focusRequester),
                    )
                    if (requestSearchFocus) {
                        LaunchedEffect(focusRequester) {
                            focusRequester.requestFocus()
                            requestSearchFocus = false
                        }
                    }
                }
                LibraryGrid(
                    darkTheme = darkTheme,
                    brandFont = brandFont,
                    query = query,
                )
            }
            BookieTabBar(
                selectedPage = BookieTabPage.Library,
                unreadIndicator = Res.drawable.conversation_unread_dot,
                modifier = Modifier.widthIn(max = 430.dp),
                onHome = onHome,
                onConversation = onConversations,
                onSentences = onSentences,
            )
            Spacer(Modifier.height((28.dp - bottomInset).coerceAtLeast(0.dp)))
        }
    }
}

@Composable
private fun LibraryGrid(
    darkTheme: Boolean,
    brandFont: FontFamily,
    query: String,
) {
    val colors = MaterialTheme.colorScheme
    val searchTerm = query.trim()
    val visibleBooks =
        if (searchTerm.isEmpty()) {
            LibraryBook.entries
        } else {
            LibraryBook.entries.filter { book ->
                stringResource(book.title).contains(searchTerm, ignoreCase = true) ||
                    stringResource(book.author).contains(searchTerm, ignoreCase = true) ||
                    book.englishTitle.contains(searchTerm, ignoreCase = true)
            }
        }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    text = stringResource(Res.string.library_title),
                    modifier = Modifier.semantics { heading() },
                    color = colors.onBackground,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 33.sp,
                    letterSpacing = (-0.81).sp,
                )
                Spacer(Modifier.height(17.dp))
                LibraryStatusSummary(darkTheme)
                Spacer(Modifier.height(15.dp))
            }
        }
        if (visibleBooks.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(Res.string.library_search_empty),
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                )
            }
        }
        items(visibleBooks, key = { it.name }) { book ->
            LibraryBookCard(book, darkTheme, brandFont)
        }
    }
}

@Composable
private fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .then(modifier),
        label = { Text(stringResource(Res.string.library_search_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    )
}

@Composable
private fun LibraryStatusSummary(darkTheme: Boolean) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LibraryStatusChip(
            stringResource(Res.string.library_reading_count, 3),
            darkTheme,
            highlighted = true,
        )
        LibraryStatusChip(stringResource(Res.string.library_saved_count, 5), darkTheme)
        LibraryStatusChip(stringResource(Res.string.library_finished_count, 2), darkTheme)
    }
}

@Composable
private fun LibraryStatusChip(
    label: String,
    darkTheme: Boolean,
    highlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val border =
        if (highlighted || darkTheme) {
            Modifier
        } else {
            Modifier.border(
                1.dp,
                colors.outlineVariant,
                shape,
            )
        }
    Box(
        modifier =
            Modifier
                .heightIn(min = 37.dp)
                .background(if (highlighted) colors.primary else colors.surface, shape)
                .then(border)
                .padding(horizontal = 15.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (highlighted) colors.onPrimary else colors.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            lineHeight = 17.sp,
            softWrap = false,
        )
    }
}

@Preview(name = "Library Light", widthDp = 430, heightDp = 932, showSystemUi = true, uiMode = 16)
@Preview(name = "Library Dark", widthDp = 430, heightDp = 932, showSystemUi = true, uiMode = 32)
@Composable
private fun LibraryScreenPreview() {
    val darkTheme = isSystemInDarkTheme()
    BookieTheme(darkTheme = darkTheme) {
        LibraryScreen(darkTheme = darkTheme, onHome = {}, onConversations = {}, onSentences = {})
    }
}

@Preview(name = "Library Header Light", widthDp = 430, uiMode = 16)
@Preview(name = "Library Header Dark", widthDp = 430, uiMode = 32)
@Composable
private fun LibraryHeaderPreview() {
    LibraryComponentPreview { darkTheme, brandFont ->
        BookieHeader(
            darkTheme = darkTheme,
            brandFont = brandFont,
            searchIcon = if (darkTheme) Res.drawable.library_search_dark else Res.drawable.library_search_light,
            onSearch = {},
        )
    }
}

@Preview(name = "Library Grid", widthDp = 430, heightDp = 760, uiMode = 16)
@Composable
private fun LibraryGridPreview() {
    LibraryComponentPreview { darkTheme, brandFont ->
        LibraryGrid(darkTheme, brandFont, query = "")
    }
}

@Preview(name = "Library Grid Empty Search", widthDp = 360, heightDp = 240, uiMode = 32)
@Composable
private fun LibraryGridEmptySearchPreview() {
    LibraryComponentPreview { darkTheme, brandFont ->
        LibraryGrid(darkTheme, brandFont, query = "어린 왕자")
    }
}

@Preview(name = "Library Search Field Light", widthDp = 360, uiMode = 16)
@Preview(name = "Library Search Field Dark", widthDp = 360, uiMode = 32)
@Composable
private fun LibrarySearchFieldPreview() {
    LibraryComponentPreview { _, _ ->
        LibrarySearchField(query = "헤르만 헤세", onQueryChange = {})
    }
}

@Preview(name = "Library Status Summary Light", widthDp = 320, uiMode = 16)
@Preview(name = "Library Status Summary Dark", widthDp = 320, uiMode = 32)
@Composable
private fun LibraryStatusSummaryPreview() {
    LibraryComponentPreview(Modifier.padding(12.dp)) { darkTheme, _ ->
        LibraryStatusSummary(darkTheme)
    }
}

@Preview(name = "Library Status Chip Light", uiMode = 16)
@Preview(name = "Library Status Chip Dark", uiMode = 32)
@Composable
private fun LibraryStatusChipPreview() {
    LibraryComponentPreview(Modifier.padding(12.dp)) { darkTheme, _ ->
        LibraryStatusChip(stringResource(Res.string.library_saved_count, 5), darkTheme)
    }
}

@Composable
internal fun LibraryComponentPreview(
    modifier: Modifier = Modifier,
    content: @Composable (darkTheme: Boolean, brandFont: FontFamily) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    BookieTheme(darkTheme = darkTheme) {
        BookieTypography { brandFont ->
            Box(Modifier.background(MaterialTheme.colorScheme.background).then(modifier)) {
                content(darkTheme, brandFont)
            }
        }
    }
}
