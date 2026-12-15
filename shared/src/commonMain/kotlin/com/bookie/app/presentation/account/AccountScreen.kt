package com.bookie.app.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.account_back
import bookie.shared.generated.resources.account_load_error
import bookie.shared.generated.resources.account_logging_out
import bookie.shared.generated.resources.account_logout
import bookie.shared.generated.resources.account_name_unknown
import bookie.shared.generated.resources.account_provider_dev
import bookie.shared.generated.resources.account_provider_format
import bookie.shared.generated.resources.account_retry
import bookie.shared.generated.resources.account_title
import com.bookie.app.domain.auth.Account
import com.bookie.app.domain.auth.AuthError
import com.bookie.app.domain.auth.AuthRepository
import com.bookie.app.domain.auth.GoogleIdTokenProvider
import com.bookie.app.presentation.conversation.ConversationTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * 계정 화면을 여는 동작. 로그인한 뒤에만 들어 있다.
 * 헤더의 설정 버튼이 이것을 읽어, 앱 구조(App.kt)를 바꾸지 않고 계정 화면으로 들어갈 수 있게 한다.
 */
internal val LocalOpenAccount = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * 임시 계정 화면: 내 정보와 로그아웃. 설정 화면이 생기면 그 안으로 옮긴다.
 *
 * 로그아웃하면 [AuthRepository.authState] 가 바뀌어 로그인 화면으로 넘어간다.
 */
@Composable
internal fun AccountScreen(
    repository: AuthRepository,
    account: Account?,
    googleIdTokenProvider: GoogleIdTokenProvider?,
    onBack: () -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var signingOut by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reloadKey) {
        loading = true
        loadFailed =
            try {
                repository.fetchAccount()
                false
            } catch (_: AuthError) {
                // 세션이 끊겼으면 authState 가 SignedOut 이 되어 로그인 화면으로 넘어간다.
                true
            }
        loading = false
    }

    AccountScreenContent(
        account = account,
        loading = loading,
        loadFailed = loadFailed,
        signingOut = signingOut,
        onBack = onBack,
        onRetry = { reloadKey++ },
        onSignOut = {
            if (!signingOut) {
                signingOut = true
                scope.launch {
                    googleIdTokenProvider?.clearCredentialState()
                    repository.signOut()
                }
            }
        },
    )
}

@Composable
private fun AccountScreenContent(
    account: Account?,
    loading: Boolean,
    loadFailed: Boolean,
    signingOut: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    ConversationTheme(isSystemInDarkTheme()) {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .safeDrawingPadding(),
        ) {
            TextButton(onClick = onBack, modifier = Modifier.padding(start = 12.dp).heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.account_back), color = colors.onSurfaceVariant, fontSize = 15.sp)
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.account_title),
                    modifier = Modifier.semantics { heading() },
                    color = colors.onBackground,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 33.sp,
                    letterSpacing = (-0.81).sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = account?.displayName ?: stringResource(Res.string.account_name_unknown),
                    color = colors.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                account?.email?.let {
                    Text(text = it, color = colors.onSurfaceVariant, fontSize = 14.sp)
                }
                account?.providers?.firstOrNull()?.let { provider ->
                    val label =
                        if (provider.equals(
                                "dev",
                                ignoreCase = true,
                            )
                        ) {
                            stringResource(Res.string.account_provider_dev)
                        } else {
                            provider.providerLabel()
                        }
                    Text(
                        text = stringResource(Res.string.account_provider_format, label),
                        color = colors.outline,
                        fontSize = 13.sp,
                    )
                }
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(top = 8.dp).size(20.dp),
                        color = colors.inverseSurface,
                        strokeWidth = 2.dp,
                    )
                } else if (loadFailed) {
                    Text(
                        text = stringResource(Res.string.account_load_error),
                        modifier = Modifier.padding(top = 8.dp),
                        color = colors.error,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                    TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(Res.string.account_retry), color = colors.onSurface)
                    }
                }
            }
            val shape = RoundedCornerShape(12.dp)
            val signingOutLabel = stringResource(Res.string.account_logging_out)
            Button(
                onClick = onSignOut,
                enabled = !signingOut,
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
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .border(1.dp, colors.outlineVariant, shape),
            ) {
                if (signingOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp).semantics { contentDescription = signingOutLabel },
                        color = colors.inverseSurface,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(Res.string.account_logout), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** 서버의 공급자 이름(`google`, `apple`)을 고유명사로. `dev` 는 문자열 리소스를 쓴다. */
private fun String.providerLabel(): String =
    when (lowercase()) {
        "google" -> "Google"
        "apple" -> "Apple"
        else -> this
    }

@Preview(name = "Light", widthDp = 430, heightDp = 872, uiMode = 16)
@Composable
private fun AccountScreenPreview() {
    AccountScreenContent(
        account = Account("u_1", "김독자", "reader@example.com", listOf("google")),
        loading = false,
        loadFailed = false,
        signingOut = false,
        onBack = {},
        onRetry = {},
        onSignOut = {},
    )
}
