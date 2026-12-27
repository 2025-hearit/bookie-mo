package read.book.bookie.shared.presentation.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import read.book.bookie.designsystem.foundation.BookieTheme

@Composable
internal fun SplashScreen(
    darkTheme: Boolean,
    onStartConversation: () -> Unit,
    onSignIn: () -> Unit,
) {
    val bodyFont = splashBodyFont()
    val brandFont = splashBrandFont()
    val safeArea = WindowInsets.safeDrawing.asPaddingValues()

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val scale = (maxWidth / 430.dp).coerceAtMost(1f)

        Column(
            modifier =
                Modifier
                    .widthIn(max = 430.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(
                        top = (92.dp * scale - safeArea.calculateTopPadding()).coerceAtLeast(12.dp),
                        bottom = (38.dp * scale - safeArea.calculateBottomPadding()).coerceAtLeast(8.dp),
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SplashLogo(scale, brandFont)
                SplashArtwork(scale, darkTheme, bodyFont, brandFont)
                SplashIntroduction(scale, bodyFont)
                Spacer(Modifier.height(28.dp))
            }

            SplashActions(scale, darkTheme, bodyFont, onStartConversation, onSignIn)
        }
    }
}

@Preview(widthDp = 430, heightDp = 932)
@Composable
private fun SplashScreenPreview() {
    BookieTheme(darkTheme = false) {
        SplashScreen(darkTheme = false, onStartConversation = {}, onSignIn = {})
    }
}
