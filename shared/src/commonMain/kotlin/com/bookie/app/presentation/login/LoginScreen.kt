package com.bookie.app.presentation.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.login_dev
import bookie.shared.generated.resources.login_error_apple_unavailable
import bookie.shared.generated.resources.login_error_canceled
import bookie.shared.generated.resources.login_error_dev_disabled
import bookie.shared.generated.resources.login_error_google_unavailable
import bookie.shared.generated.resources.login_error_network
import bookie.shared.generated.resources.login_error_no_account
import bookie.shared.generated.resources.login_error_not_configured
import bookie.shared.generated.resources.login_error_rejected
import bookie.shared.generated.resources.login_error_server
import bookie.shared.generated.resources.login_error_session_expired
import bookie.shared.generated.resources.login_error_unknown
import bookie.shared.generated.resources.login_google
import bookie.shared.generated.resources.login_in_progress
import bookie.shared.generated.resources.login_tagline
import bookie.shared.generated.resources.unbounded_bold
import com.bookie.app.domain.auth.AppleSignInProvider
import com.bookie.app.domain.auth.GoogleIdTokenProvider
import com.bookie.app.presentation.conversation.ConversationTheme
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * @param googleIdTokenProvider null 이면 Google 버튼을 숨긴다 (iOS)
 * @param appleSignInProvider null 이면 Apple 버튼을 숨긴다 (Android)
 * @param devLoginEnabled 개발용 로그인 버튼을 보여 줄지. 디버그 빌드에서만 true
 */
@Composable
internal fun LoginScreen(
    viewModel: LoginViewModel,
    googleIdTokenProvider: GoogleIdTokenProvider?,
    appleSignInProvider: AppleSignInProvider?,
    devLoginEnabled: Boolean,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LoginScreenContent(
        uiState = uiState,
        onGoogle = googleIdTokenProvider?.let { provider -> { viewModel.signInWithGoogle(provider) } },
        onApple = appleSignInProvider?.let { provider -> { viewModel.signInWithApple(provider) } },
        onDevLogin = if (devLoginEnabled) viewModel::signInForDevelopment else null,
    )
}

@Composable
private fun LoginScreenContent(
    uiState: LoginUiState,
    onGoogle: (() -> Unit)?,
    onApple: (() -> Unit)?,
    onDevLogin: (() -> Unit)?,
) {
    ConversationTheme(isSystemInDarkTheme()) {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Wordmark()
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.login_tagline),
                color = colors.onSurfaceVariant,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))

            val errorText = uiState.error?.let { stringResource(it.message()) }
            if (errorText != null) {
                Text(
                    text = errorText,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    color = colors.error,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )
            }

            if (onApple != null) {
                AppleButton(loading = uiState.loading, onClick = onApple)
            }
            if (onGoogle != null) {
                if (onApple != null) Spacer(Modifier.height(12.dp))
                GoogleButton(loading = uiState.loading, onClick = onGoogle)
            }
            if (onDevLogin != null) {
                TextButton(
                    onClick = onDevLogin,
                    enabled = !uiState.loading,
                    modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.login_dev),
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Wordmark() {
    val colors = MaterialTheme.colorScheme
    val wordmarkFont = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(44.dp).background(colors.inverseSurface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "B",
                color = colors.inverseOnSurface,
                fontFamily = wordmarkFont,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
        Text(
            text = "Bookie",
            modifier = Modifier.padding(start = 12.dp),
            color = colors.onBackground,
            fontFamily = wordmarkFont,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = (-1.2).sp,
        )
    }
}

@Composable
private fun GoogleButton(
    loading: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val progressLabel = stringResource(Res.string.login_in_progress)
    Button(
        onClick = onClick,
        enabled = !loading,
        shape = shape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.surface,
                contentColor = colors.onSurface,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.onSurfaceVariant,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .border(1.dp, colors.outlineVariant, shape),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp).semantics { contentDescription = progressLabel },
                color = colors.inverseSurface,
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = stringResource(Res.string.login_google),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Apple HIG: 시스템 버튼(`ASAuthorizationAppleIDButton`)을 그대로 쓴다. 로그인 중에는 같은 자리에 진행 표시를 둔다.
 * 높이는 HIG 최소(44pt)보다 큰 52dp 로 Google 버튼과 맞춘다.
 */
@Composable
private fun AppleButton(
    loading: Boolean,
    onClick: () -> Unit,
) {
    val modifier = Modifier.fillMaxWidth().height(52.dp)
    if (loading) {
        val progressLabel = stringResource(Res.string.login_in_progress)
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.inverseSurface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp).semantics { contentDescription = progressLabel },
                color = MaterialTheme.colorScheme.inverseOnSurface,
                strokeWidth = 2.dp,
            )
        }
    } else {
        AppleSignInButton(onClick = onClick, modifier = modifier)
    }
}

private fun LoginError.message(): StringResource =
    when (this) {
        LoginError.NoGoogleAccount -> Res.string.login_error_no_account
        LoginError.Canceled -> Res.string.login_error_canceled
        LoginError.GoogleUnavailable -> Res.string.login_error_google_unavailable
        LoginError.AppleUnavailable -> Res.string.login_error_apple_unavailable
        LoginError.NotConfigured -> Res.string.login_error_not_configured
        LoginError.Network -> Res.string.login_error_network
        LoginError.Rejected -> Res.string.login_error_rejected
        LoginError.DevLoginDisabled -> Res.string.login_error_dev_disabled
        LoginError.ServerUnavailable -> Res.string.login_error_server
        LoginError.SessionExpired -> Res.string.login_error_session_expired
        LoginError.Unknown -> Res.string.login_error_unknown
    }

@Preview(name = "Light", widthDp = 430, heightDp = 872, uiMode = 16)
@Preview(name = "Dark", widthDp = 430, heightDp = 872, uiMode = 32)
@Composable
private fun LoginScreenPreview() {
    LoginScreenContent(uiState = LoginUiState(error = LoginError.Network), onGoogle = {}, onApple = null, onDevLogin = {})
}
