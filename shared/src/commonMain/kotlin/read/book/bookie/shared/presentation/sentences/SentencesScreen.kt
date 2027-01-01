package read.book.bookie.shared.presentation.sentences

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_unread_dot
import bookie.shared.generated.resources.library_search_dark
import bookie.shared.generated.resources.library_search_light
import bookie.shared.generated.resources.sentences_count_all
import bookie.shared.generated.resources.sentences_count_conversation
import bookie.shared.generated.resources.sentences_count_liked
import bookie.shared.generated.resources.sentences_count_memo
import bookie.shared.generated.resources.sentences_description
import bookie.shared.generated.resources.sentences_title
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.foundation.BookieTypography
import read.book.bookie.shared.presentation.common.BookieHeader
import read.book.bookie.shared.presentation.common.BookieTabBar
import read.book.bookie.shared.presentation.common.BookieTabPage

@Composable
internal fun SentencesScreen(
    darkTheme: Boolean,
    onHome: () -> Unit,
    onConversations: () -> Unit,
    onLibrary: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2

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
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            start = 20.dp,
                            top = 20.dp,
                            end = 20.dp,
                            bottom = 24.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SentencesGridHeader(darkTheme)
                    }
                    items(
                        items = SavedSentence.entries,
                        key = { it.name },
                        span = { GridItemSpan(if (it.fullWidth) maxLineSpan else 1) },
                    ) { sentence ->
                        SentenceCard(sentence, darkTheme, brandFont)
                    }
                }
            }
            BookieTabBar(
                selectedPage = BookieTabPage.Sentences,
                unreadIndicator = Res.drawable.conversation_unread_dot,
                modifier = Modifier.widthIn(max = 430.dp),
                onHome = onHome,
                onConversation = onConversations,
                onLibrary = onLibrary,
            )
            Spacer(Modifier.height((28.dp - bottomInset).coerceAtLeast(0.dp)))
        }
    }
}

@Composable
private fun SentencesGridHeader(darkTheme: Boolean) {
    val colors = MaterialTheme.colorScheme
    val sentences = SavedSentence.entries
    Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp)) {
        Text(
            text = stringResource(Res.string.sentences_title),
            modifier = Modifier.semantics { heading() },
            color = colors.onBackground,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 33.sp,
            letterSpacing = (-0.81).sp,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = stringResource(Res.string.sentences_description),
            color = colors.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SentenceCountChip(
                stringResource(Res.string.sentences_count_all, sentences.size),
                darkTheme,
                highlighted = true,
            )
            SentenceCountChip(
                stringResource(
                    Res.string.sentences_count_liked,
                    sentences.count { it.liked },
                ),
                darkTheme,
            )
            SentenceCountChip(
                stringResource(
                    Res.string.sentences_count_memo,
                    sentences.count { it.memoCount > 0 },
                ),
                darkTheme,
            )
            SentenceCountChip(
                stringResource(
                    Res.string.sentences_count_conversation,
                    sentences.count { it.fromConversation },
                ),
                darkTheme,
            )
        }
    }
}

@Composable
private fun SentenceCountChip(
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
    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Text(
            text = label,
            color = if (highlighted) colors.onPrimary else colors.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            lineHeight = 17.sp,
            modifier =
                Modifier
                    .background(if (highlighted) colors.primary else colors.surface, shape)
                    .then(border)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
        )
    }
}

@Preview(name = "Sentences Light", widthDp = 430, heightDp = 932, showSystemUi = true, uiMode = 16)
@Preview(name = "Sentences Dark", widthDp = 430, heightDp = 932, showSystemUi = true, uiMode = 32)
@Preview(name = "Sentences Large Text", widthDp = 320, heightDp = 760, fontScale = 2f, showSystemUi = true, uiMode = 16)
@Composable
private fun SentencesScreenPreview() {
    val darkTheme = isSystemInDarkTheme()
    BookieTheme(darkTheme) {
        SentencesScreen(darkTheme, onHome = {}, onConversations = {}, onLibrary = {})
    }
}

@Preview(name = "Sentence Summary Light", widthDp = 390, uiMode = 16)
@Preview(name = "Sentence Summary Dark", widthDp = 390, uiMode = 32)
@Composable
private fun SentencesGridHeaderPreview() {
    SentencesComponentPreview(Modifier.padding(12.dp)) { darkTheme, _ ->
        SentencesGridHeader(darkTheme)
    }
}

@Preview(name = "Sentence Count Chips Light", uiMode = 16)
@Preview(name = "Sentence Count Chips Dark", uiMode = 32)
@Composable
private fun SentenceCountChipPreview() {
    SentencesComponentPreview(Modifier.padding(12.dp)) { darkTheme, _ ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SentenceCountChip(
                label = stringResource(Res.string.sentences_count_all, SavedSentence.entries.size),
                darkTheme = darkTheme,
                highlighted = true,
            )
            SentenceCountChip(
                label = stringResource(Res.string.sentences_count_liked, SavedSentence.entries.count { it.liked }),
                darkTheme = darkTheme,
            )
        }
    }
}

@Composable
internal fun SentencesComponentPreview(
    modifier: Modifier = Modifier,
    content: @Composable (darkTheme: Boolean, brandFont: FontFamily) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    BookieTheme(darkTheme) {
        BookieTypography { brandFont ->
            Box(Modifier.background(MaterialTheme.colorScheme.background).then(modifier)) {
                content(darkTheme, brandFont)
            }
        }
    }
}
