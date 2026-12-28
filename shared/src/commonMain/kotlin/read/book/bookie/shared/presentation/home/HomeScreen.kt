package read.book.bookie.shared.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_logout
import bookie.shared.generated.resources.auth_sign_in
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.foundation.BookieTypography
import read.book.bookie.shared.presentation.common.BookieHeader

@Composable
internal fun HomeScreen(
    darkTheme: Boolean,
    onConversations: () -> Unit,
    onOpenBook: () -> Unit,
    onLibrary: () -> Unit,
    onSentences: () -> Unit,
    onLogout: (() -> Unit)? = null,
    onSignIn: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val topInset = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()

    BookieTypography { brandFont ->
        Box(
            Modifier.fillMaxSize().background(colors.background).clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            HomeHeaderGlow(darkTheme)
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .widthIn(max = 430.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = (48.dp - topInset).coerceAtLeast(4.dp), bottom = 24.dp),
                ) {
                    BookieHeader(
                        darkTheme,
                        brandFont,
                        trailingAction = {
                            if (onLogout != null) {
                                TextButton(onClick = onLogout) { Text(stringResource(Res.string.auth_logout)) }
                            } else if (onSignIn != null) {
                                TextButton(onClick = onSignIn) { Text(stringResource(Res.string.auth_sign_in)) }
                            }
                        },
                    )
                    Spacer(Modifier.height(20.dp))
                    HomeGreeting()
                    Spacer(Modifier.height(20.dp))
                    FeaturedCharacter(
                        darkTheme = darkTheme,
                        brandFont = brandFont,
                        onConversation = onConversations,
                        onOpenBook = onOpenBook,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    HomeRecentConversations(onConversations)
                    Spacer(Modifier.height(18.dp))
                    HomeCharacters()
                }
                HomeTabBar(onConversations, onLibrary, onSentences)
            }
        }
    }
}

@Preview(name = "Home Light", widthDp = 430, heightDp = 932, showSystemUi = true, uiMode = 16)
@Composable
private fun HomeLightPreview() {
    BookieTheme(darkTheme = false) {
        HomeScreen(
            darkTheme = false,
            onConversations = {},
            onOpenBook = {},
            onLibrary = {},
            onSentences = {},
        )
    }
}

@Preview(name = "Home Dark", widthDp = 430, heightDp = 932, showSystemUi = true, uiMode = 32)
@Composable
private fun HomeDarkPreview() {
    BookieTheme(darkTheme = true) {
        HomeScreen(
            darkTheme = true,
            onConversations = {},
            onOpenBook = {},
            onLibrary = {},
            onSentences = {},
        )
    }
}
