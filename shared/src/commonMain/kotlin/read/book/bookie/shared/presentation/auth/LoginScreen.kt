package read.book.bookie.shared.presentation.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_apple_logo
import bookie.shared.generated.resources.auth_apple_sign_in
import bookie.shared.generated.resources.auth_continue_as_guest
import bookie.shared.generated.resources.auth_google_logo
import bookie.shared.generated.resources.auth_google_sign_in
import bookie.shared.generated.resources.auth_intro_description
import bookie.shared.generated.resources.auth_intro_title
import bookie.shared.generated.resources.auth_login_terms
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieSocialLoginButton
import read.book.bookie.designsystem.component.BookieSocialLoginStyle
import read.book.bookie.designsystem.foundation.BookieColors
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.designsystem.foundation.bookieTextStyles
import read.book.bookie.shared.presentation.common.SystemBarsAppearance

private val LoginArtworkReferenceWidth = 430.dp
private val LoginHeadlineTop = 578.dp
private val LoginContentMinHeight = 354.dp

@Composable
internal fun LoginScreen(
    darkTheme: Boolean,
    onAppleSignIn: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    busy: Boolean = false,
    error: StringResource? = null,
) {
    val colors = if (darkTheme) BookieColors.Dark else BookieColors.Light
    val sky = if (darkTheme) Color(0xFF2F5F8C) else Color(0xFF3B5B7F)
    val scrollState = rememberScrollState()
    val textStyles = bookieTextStyles()

    SystemBarsAppearance(dark = true, navigationBarDark = darkTheme)
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        contentAlignment = Alignment.TopCenter,
    ) {
        val widthScale = (maxWidth / LoginArtworkReferenceWidth).coerceAtMost(1f)
        // 짧은 화면에서는 일러스트를 줄여 로그인 버튼 공간을 확보한다. 더 큰 글꼴은 스크롤로 수용한다.
        val scale =
            ((maxHeight - LoginContentMinHeight) / LoginHeadlineTop).coerceIn(
                widthScale * 0.75f,
                widthScale,
            )
        val density = LocalDensity.current
        val topInset = WindowInsets.safeDrawing.getTop(density)
        Box(
            Modifier.fillMaxSize().verticalScroll(scrollState),
            contentAlignment = Alignment.TopCenter,
        ) {
            LoginArtwork(
                darkTheme = darkTheme,
                background = colors.background,
                sky = sky,
                width = LoginArtworkReferenceWidth * scale,
                scale = scale,
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(LoginHeadlineTop * scale))
                Text(
                    text = stringResource(Res.string.auth_intro_title),
                    color = colors.text,
                    style =
                        textStyles.screenTitle.copy(
                            fontSize = 30.sp,
                            lineHeight = 40.sp,
                            letterSpacing = (-1).sp,
                        ),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.auth_intro_description),
                    color = colors.textSub,
                    style = textStyles.bodyValue.copy(lineHeight = 20.sp),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(27.dp))
                LoginActions(
                    darkTheme = darkTheme,
                    colors = colors,
                    onAppleSignIn = onAppleSignIn,
                    onGoogleSignIn = onGoogleSignIn,
                    onContinueAsGuest = onContinueAsGuest,
                    busy = busy,
                    error = error,
                    modifier = Modifier.widthIn(max = 382.dp).fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }
        }
        if (scrollState.value != 0 && topInset > 0) {
            val insetHeight = with(density) { topInset.toDp() }
            // 콘텐츠가 상태바 뒤로 스크롤될 때도 밝은 시스템 아이콘이 파란 배경 위에 놓이게 한다.
            Spacer(Modifier.fillMaxWidth().height(insetHeight).background(sky))
        }
    }
}

@Composable
private fun LoginActions(
    darkTheme: Boolean,
    colors: BookieColors,
    onAppleSignIn: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    busy: Boolean,
    error: StringResource?,
    modifier: Modifier = Modifier,
) {
    val textStyles = bookieTextStyles()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BookieSocialLoginButton(
            label = stringResource(Res.string.auth_apple_sign_in),
            style = if (darkTheme) BookieSocialLoginStyle.AppleWhite else BookieSocialLoginStyle.AppleBlack,
            onClick = onAppleSignIn,
            enabled = !busy,
            logo = {
                Image(
                    painter = painterResource(Res.drawable.auth_apple_logo),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(if (darkTheme) Color.Black else Color.White),
                )
            },
        )
        BookieSocialLoginButton(
            label = stringResource(Res.string.auth_google_sign_in),
            style = if (darkTheme) BookieSocialLoginStyle.GoogleDark else BookieSocialLoginStyle.GoogleLight,
            onClick = onGoogleSignIn,
            modifier = Modifier.heightIn(min = 51.dp),
            enabled = !busy,
            logo = {
                Image(
                    painterResource(Res.drawable.auth_google_logo),
                    contentDescription = null,
                )
            },
        )
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let {
            Text(
                text = stringResource(it),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
                style = textStyles.supportingText,
                textAlign = TextAlign.Center,
            )
        }
        TextButton(
            onClick = onContinueAsGuest,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(Res.string.auth_continue_as_guest),
                color = if (busy) colors.textMuted else colors.textSub,
                style = textStyles.bodyValue.copy(fontWeight = FontWeight.Medium),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = stringResource(Res.string.auth_login_terms),
            color = if (darkTheme) colors.textMuted else colors.textSub,
            style = textStyles.caption.copy(fontSize = 11.sp),
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(widthDp = 430, heightDp = 932)
@Composable
private fun LightLoginScreenPreview() {
    BookieTheme(darkTheme = false) {
        LoginScreen(false, onAppleSignIn = {}, onGoogleSignIn = {}, onContinueAsGuest = {})
    }
}

@Preview(widthDp = 430, heightDp = 932)
@Composable
private fun DarkLoginScreenPreview() {
    BookieTheme(darkTheme = true) {
        LoginScreen(true, onAppleSignIn = {}, onGoogleSignIn = {}, onContinueAsGuest = {})
    }
}
