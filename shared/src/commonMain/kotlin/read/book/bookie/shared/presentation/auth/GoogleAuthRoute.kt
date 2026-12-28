package read.book.bookie.shared.presentation.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_cancel
import bookie.shared.generated.resources.auth_google_logo
import bookie.shared.generated.resources.auth_google_not_configured
import bookie.shared.generated.resources.auth_google_sign_in
import bookie.shared.generated.resources.auth_google_sign_in_error
import bookie.shared.generated.resources.auth_logout
import bookie.shared.generated.resources.auth_logout_confirm
import bookie.shared.generated.resources.auth_logout_error
import bookie.shared.generated.resources.auth_sign_in_title
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import read.book.bookie.designsystem.component.BookieSocialLoginButton
import read.book.bookie.designsystem.component.BookieSocialLoginStyle
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.BookieApp
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.AuthStatus
import read.book.bookie.shared.presentation.splash.SplashScreen

@Composable
internal fun GoogleAuthRoute(
    requestGoogleIdToken: (suspend () -> String?)?,
    clearCredentialState: suspend () -> Unit,
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
) {
    val session = koinInject<AuthSession>()
    val authStatus by session.status.collectAsState()
    val scope = rememberCoroutineScope()
    val darkTheme = isSystemInDarkTheme()
    var showDialog by rememberSaveable(authStatus) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember(authStatus) { mutableStateOf<StringResource?>(null) }

    LaunchedEffect(session) { session.loadCredentials() }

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

    val openDialog = {
        error = null
        showDialog = true
    }
    val dismissDialog = { if (!busy) showDialog = false }

    BookieTheme(darkTheme) {
        when (val status = authStatus) {
            AuthStatus.Restoring -> {
                Box(Modifier.fillMaxSize())
            }

            AuthStatus.SignedOut -> {
                SplashScreen(
                    darkTheme,
                    onStartConversation = openDialog,
                    onSignIn = openDialog,
                )
            }

            is AuthStatus.SignedIn -> {
                // 로그아웃 시 리더의 메모와 위치를 담은 ViewModelStore도 함께 정리한다.
                key(status) {
                    val sessionOwner = rememberViewModelStoreOwner(parent = LocalViewModelStoreOwner.current)
                    CompositionLocalProvider(LocalViewModelStoreOwner provides sessionOwner) {
                        BookieApp(systemBackHandler, onLogout = openDialog, readerAccountId = status.accountId)
                    }
                }
            }
        }

        if (authStatus == AuthStatus.SignedOut && showDialog) {
            AlertDialog(
                onDismissRequest = dismissDialog,
                title = { Text(stringResource(Res.string.auth_sign_in_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BookieSocialLoginButton(
                            label = stringResource(Res.string.auth_google_sign_in),
                            style = if (darkTheme) BookieSocialLoginStyle.GoogleDark else BookieSocialLoginStyle.GoogleLight,
                            onClick = {
                                if (requestGoogleIdToken == null) {
                                    error = Res.string.auth_google_not_configured
                                } else {
                                    launchAuthAction(Res.string.auth_google_sign_in_error) {
                                        requestGoogleIdToken()?.let { session.signInWithGoogle(it) }
                                    }
                                }
                            },
                            enabled = !busy,
                            logo = {
                                Image(
                                    painterResource(Res.drawable.auth_google_logo),
                                    contentDescription = null,
                                )
                            },
                        )
                        if (busy) LinearProgressIndicator()
                        error?.let { Text(stringResource(it)) }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = dismissDialog,
                        enabled = !busy,
                    ) { Text(stringResource(Res.string.auth_cancel)) }
                },
            )
        } else if (authStatus is AuthStatus.SignedIn && showDialog) {
            AlertDialog(
                onDismissRequest = dismissDialog,
                title = { Text(stringResource(Res.string.auth_logout_confirm)) },
                text = {
                    if (busy) LinearProgressIndicator()
                    error?.let { Text(stringResource(it)) }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            launchAuthAction(Res.string.auth_logout_error) {
                                session.signOut(scope)
                                clearCredentialState()
                            }
                        },
                        enabled = !busy,
                    ) { Text(stringResource(Res.string.auth_logout)) }
                },
                dismissButton = {
                    TextButton(
                        onClick = dismissDialog,
                        enabled = !busy,
                    ) { Text(stringResource(Res.string.auth_cancel)) }
                },
            )
        }
    }
}
