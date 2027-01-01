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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.splash_error_apple
import bookie.shared.generated.resources.splash_error_network
import bookie.shared.generated.resources.splash_error_server
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.presentation.splash.contract.SignInError
import read.book.bookie.shared.presentation.splash.contract.SplashEffect
import read.book.bookie.shared.presentation.splash.contract.SplashIntent
import read.book.bookie.shared.presentation.splash.contract.SplashUiState

@Composable
internal fun SplashRoute(
    darkTheme: Boolean,
    onHome: () -> Unit,
    onSignIn: () -> Unit,
) {
    val viewModel = koinViewModel<SplashViewModel>()
    val uiState by viewModel.state.collectAsState()
    val currentOnHome by rememberUpdatedState(onHome)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SplashEffect.OpenHome -> currentOnHome()
            }
        }
    }

    SplashScreen(darkTheme = darkTheme, uiState = uiState, onIntent = viewModel::onIntent, onSignIn = onSignIn)
}

@Composable
private fun SplashScreen(
    darkTheme: Boolean,
    uiState: SplashUiState,
    onIntent: (SplashIntent) -> Unit,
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

            if (uiState.canSignInWithApple) {
                AppleSplashActions(
                    scale = scale,
                    bodyFont = bodyFont,
                    isSigningIn = uiState.isSigningIn,
                    onSignInWithApple = { onIntent(SplashIntent.SignInWithApple) },
                    onBrowse = { onIntent(SplashIntent.ContinueAsGuest) },
                )
            } else {
                SplashActions(
                    scale = scale,
                    darkTheme = darkTheme,
                    bodyFont = bodyFont,
                    onStartConversation = { onIntent(SplashIntent.ContinueAsGuest) },
                    onSignIn = onSignIn,
                )
            }
        }
    }

    uiState.error?.let { error ->
        NoticeDialog(
            text =
                stringResource(
                    when (error) {
                        SignInError.Network -> Res.string.splash_error_network
                        SignInError.Server -> Res.string.splash_error_server
                        SignInError.Apple -> Res.string.splash_error_apple
                    },
                ),
            onDismiss = { onIntent(SplashIntent.DismissError) },
        )
    }
}

@Preview(widthDp = 430, heightDp = 932)
@Composable
private fun SplashScreenPreview() {
    BookieTheme(darkTheme = false) {
        SplashScreen(darkTheme = false, uiState = SplashUiState(canSignInWithApple = false), onIntent = {}, onSignIn = {})
    }
}
