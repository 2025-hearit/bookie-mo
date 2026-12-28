package read.book.bookie.shared.presentation.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.bookie_launch_mark
import org.jetbrains.compose.resources.painterResource
import read.book.bookie.designsystem.foundation.BookieTheme

@Composable
internal fun SessionRestoreSplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.bookie_launch_mark),
            contentDescription = null,
            modifier = Modifier.size(112.dp),
        )
    }
}

@Preview(widthDp = 430, heightDp = 932)
@Composable
private fun LightSessionRestoreSplashPreview() {
    BookieTheme(darkTheme = false) { SessionRestoreSplashScreen() }
}

@Preview(widthDp = 430, heightDp = 932)
@Composable
private fun DarkSessionRestoreSplashPreview() {
    BookieTheme(darkTheme = true) { SessionRestoreSplashScreen() }
}
