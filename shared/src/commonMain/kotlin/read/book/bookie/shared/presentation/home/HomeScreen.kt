package read.book.bookie.shared.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.foundation.BookieTypography
import read.book.bookie.shared.presentation.common.BookieTabBar
import read.book.bookie.shared.presentation.common.BookieTabPage
import read.book.bookie.shared.presentation.common.SystemBarsAppearance

/** 이만큼 올리면 상태바 뒤가 밝은 배경이 된다. */
private val StatusBarSwitchOffset = 350.dp

/**
 * @param featured 상단에 크게 나오는 인물. 앱을 켤 때 한 번 고르고, 탭을 오가거나 화면을 돌려도 그대로다.
 * @param onOpenBook 상단 인물이 나오는 책의 ID 를 넘긴다.
 */
@Composable
internal fun HomeScreen(
    darkTheme: Boolean,
    onConversations: () -> Unit,
    onOpenBook: (bookId: String) -> Unit,
    onLibrary: () -> Unit,
    onSentences: () -> Unit,
    onLogout: (() -> Unit)? = null,
    onSignIn: (() -> Unit)? = null,
    featured: HomeCharacter = rememberSaveable { HomeCharacter.entries.random() },
) {
    val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val scrollState = rememberScrollState()
    val switchOffset = with(LocalDensity.current) { StatusBarSwitchOffset.roundToPx() }
    val heroBehindStatusBar by remember(scrollState, switchOffset) {
        derivedStateOf { scrollState.value < switchOffset }
    }
    val others = remember(featured) { HomeCharacter.entries.filter { it != featured }.toImmutableList() }
    SystemBarsAppearance(dark = darkTheme || heroBehindStatusBar, navigationBarDark = darkTheme)

    BookieTypography { brandFont ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomeHero(
                    character = featured,
                    brandFont = brandFont,
                    topInset = topInset,
                    onConversation = onConversations,
                    onOpenBook = { onOpenBook(featured.book.id) },
                    onLogout = onLogout,
                    onSignIn = onSignIn,
                )
                Column(Modifier.widthIn(max = HomeMaxWidth).fillMaxWidth()) {
                    Spacer(Modifier.height(22.dp))
                    HomeCharacters(others)
                    Spacer(Modifier.height(20.dp))
                    HomeRecentConversations(onConversations)
                    Spacer(Modifier.height(40.dp))
                }
            }
            BookieTabBar(
                selectedPage = BookieTabPage.Home,
                unreadIndicator = null,
                modifier = Modifier.widthIn(max = HomeMaxWidth),
                onConversation = onConversations,
                onLibrary = onLibrary,
                onSentences = onSentences,
            )
        }
    }
}

@Preview(name = "Home Light", widthDp = 430, heightDp = 1130, showSystemUi = true, uiMode = 16)
@Composable
private fun HomeLightPreview() {
    HomePreview(darkTheme = false, HomeCharacter.Demian)
}

@Preview(name = "Home Dark", widthDp = 430, heightDp = 1130, showSystemUi = true, uiMode = 32)
@Composable
private fun HomeDarkPreview() {
    HomePreview(darkTheme = true, HomeCharacter.Demian)
}

@Preview(name = "Home Elizabeth Narrow", widthDp = 360, heightDp = 1130, uiMode = 16)
@Composable
private fun HomeElizabethPreview() {
    HomePreview(darkTheme = false, HomeCharacter.Elizabeth)
}

@Composable
private fun HomePreview(
    darkTheme: Boolean,
    featured: HomeCharacter,
) {
    BookieTheme(darkTheme) {
        HomeScreen(
            darkTheme = darkTheme,
            onConversations = {},
            onOpenBook = {},
            onLibrary = {},
            onSentences = {},
            featured = featured,
        )
    }
}
