package read.book.bookie.shared.presentation.auth

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_apple_sign_in_error
import bookie.shared.generated.resources.auth_apple_unavailable
import bookie.shared.generated.resources.auth_cancel
import bookie.shared.generated.resources.auth_google_not_configured
import bookie.shared.generated.resources.auth_google_sign_in_error
import bookie.shared.generated.resources.auth_logout
import bookie.shared.generated.resources.auth_logout_confirm
import bookie.shared.generated.resources.auth_logout_error
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.BookieApp
import read.book.bookie.shared.data.auth.AppleCredential
import read.book.bookie.shared.data.auth.AppleNonce
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.AuthStatus
import read.book.bookie.shared.presentation.splash.SessionRestoreSplashScreen

/**
 * @param requestGoogleIdToken 사용자가 취소하면 null을 준다. Google 로그인 설정이 없는 빌드는 null
 * @param requestAppleCredential 원본 nonce의 SHA-256 hex를 받는다. 사용자가 취소하면 null을 준다. Android는 아직 null
 */
@Composable
internal fun GoogleAuthRoute(
    requestGoogleIdToken: (suspend () -> String?)?,
    requestAppleCredential: (suspend (hashedNonce: String) -> AppleCredential?)?,
    clearCredentialState: suspend () -> Unit,
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
) {
    val session = koinInject<AuthSession>()
    val authStatus by session.status.collectAsState()
    val scope = rememberCoroutineScope()
    val darkTheme = isSystemInDarkTheme()
    var showLogoutDialog by rememberSaveable(authStatus) { mutableStateOf(false) }
    var browsingAsGuest by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember(authStatus) { mutableStateOf<StringResource?>(null) }

    LaunchedEffect(session) { session.getOrRestoreCredentials() }

    fun launchAuthAction(
        failure: StringResource,
        action: suspend () -> Unit,
    ) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                error = failure
            } finally {
                busy = false
            }
        }
    }

    val openLogoutDialog = {
        error = null
        showLogoutDialog = true
    }
    val dismissLogoutDialog = { if (!busy) showLogoutDialog = false }

    BookieTheme(darkTheme) {
        when (val status = authStatus) {
            AuthStatus.Restoring -> {
                SessionRestoreSplashScreen()
            }

            AuthStatus.SignedOut -> {
                if (browsingAsGuest) {
                    BookieApp(
                        systemBackHandler = systemBackHandler,
                        onSignInRequired = { browsingAsGuest = false },
                    )
                } else {
                    LoginScreen(
                        darkTheme = darkTheme,
                        onAppleSignIn = {
                            if (requestAppleCredential == null) {
                                error = Res.string.auth_apple_unavailable
                            } else {
                                launchAuthAction(Res.string.auth_apple_sign_in_error) {
                                    val nonce = AppleNonce.create()
                                    requestAppleCredential(nonce.hashed)?.let { session.signInWithApple(it, nonce) }
                                }
                            }
                        },
                        onGoogleSignIn = {
                            if (requestGoogleIdToken == null) {
                                error = Res.string.auth_google_not_configured
                            } else {
                                launchAuthAction(Res.string.auth_google_sign_in_error) {
                                    requestGoogleIdToken()?.let { session.signInWithGoogle(it) }
                                }
                            }
                        },
                        onContinueAsGuest = {
                            error = null
                            browsingAsGuest = true
                        },
                        busy = busy,
                        error = error,
                    )
                }
            }

            is AuthStatus.SignedIn -> {
                // 로그아웃 시 리더의 메모와 위치를 담은 ViewModelStore도 함께 정리한다.
                key(status) {
                    val sessionOwner =
                        rememberViewModelStoreOwner(parent = LocalViewModelStoreOwner.current)
                    CompositionLocalProvider(LocalViewModelStoreOwner provides sessionOwner) {
                        BookieApp(
                            systemBackHandler,
                            onLogout = openLogoutDialog,
                            readerSession = status,
                        )
                    }
                }
            }
        }

        if (authStatus is AuthStatus.SignedIn && showLogoutDialog) {
            AlertDialog(
                onDismissRequest = dismissLogoutDialog,
                title = { Text(stringResource(Res.string.auth_logout_confirm)) },
                text = {
                    if (busy) LinearProgressIndicator()
                    error?.let { Text(stringResource(it)) }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            launchAuthAction(Res.string.auth_logout_error) {
                                session.signOut()
                                clearCredentialState()
                            }
                        },
                        enabled = !busy,
                    ) { Text(stringResource(Res.string.auth_logout)) }
                },
                dismissButton = {
                    TextButton(
                        onClick = dismissLogoutDialog,
                        enabled = !busy,
                    ) { Text(stringResource(Res.string.auth_cancel)) }
                },
            )
        }
    }
}
