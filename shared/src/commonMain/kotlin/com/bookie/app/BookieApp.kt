package com.bookie.app

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookie.app.domain.auth.AuthRepository
import com.bookie.app.domain.auth.AuthState
import com.bookie.app.domain.auth.GoogleIdTokenProvider
import com.bookie.app.presentation.account.AccountScreen
import com.bookie.app.presentation.account.LocalOpenAccount
import com.bookie.app.presentation.conversation.ConversationTheme
import com.bookie.app.presentation.login.LoginScreen
import com.bookie.app.presentation.login.LoginViewModel
import com.bookie.app.presentation.store.BookStoreViewModel
import com.bookie.app.presentation.store.LocalBookStore

/**
 * 로그인에 필요한 것. 플랫폼 진입점이 만든다 (Android: `createAndroidAppAuth`).
 *
 * @param googleIdTokenProvider null 이면 Google 로그인 버튼을 숨긴다
 * @param devLoginEnabled 개발용 로그인 버튼을 보여 줄지. 디버그 빌드에서만 true
 */
class AppAuth internal constructor(
    internal val repository: AuthRepository,
    internal val googleIdTokenProvider: GoogleIdTokenProvider?,
    internal val devLoginEnabled: Boolean,
)

/**
 * 로그인을 거쳐 [App] 을 보여 준다. 로그인하지 않았으면 로그인 화면, 로그인했으면 기존 홈.
 * 헤더의 설정 버튼([LocalOpenAccount])으로 계정 화면(로그아웃)에 들어간다.
 *
 * @param billing 책 구매. 있으면 로그인한 뒤 스토어의 구매를 서버에 다시 보내고(복원), 화면에 [LocalBookStore] 로 준다
 */
@Composable
fun BookieApp(
    auth: AppAuth,
    billing: AppBilling? = null,
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
) {
    val authState by auth.repository.authState.collectAsStateWithLifecycle()
    LaunchedEffect(auth.repository) {
        if (auth.repository.authState.value == AuthState.Unknown) auth.repository.restore()
    }

    when (val state = authState) {
        AuthState.Unknown -> {
            ConversationTheme(isSystemInDarkTheme()) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            }
        }

        is AuthState.SignedOut -> {
            val viewModel = viewModel(key = "login-expired-${state.expired}") { LoginViewModel(auth.repository, state.expired) }
            LoginScreen(
                viewModel = viewModel,
                googleIdTokenProvider = auth.googleIdTokenProvider,
                devLoginEnabled = auth.devLoginEnabled,
            )
        }

        is AuthState.SignedIn -> {
            val bookStore = billing?.let { b -> viewModel(key = "book-store") { BookStoreViewModel(b.createStore) } }
            LaunchedEffect(bookStore, state.account?.id) { bookStore?.onSignedIn(state.account?.id) }
            var showAccount by rememberSaveable { mutableStateOf(false) }
            val closeAccount = { showAccount = false }
            // 계정 화면을 닫으면 App 의 화면 상태(열려 있던 탭 등)로 돌아가도록 보관한다.
            val stateHolder = rememberSaveableStateHolder()
            if (showAccount) {
                systemBackHandler(true, closeAccount)
                AccountScreen(
                    repository = auth.repository,
                    account = state.account,
                    googleIdTokenProvider = auth.googleIdTokenProvider,
                    onBack = closeAccount,
                )
            } else {
                stateHolder.SaveableStateProvider("app") {
                    CompositionLocalProvider(
                        LocalOpenAccount provides { showAccount = true },
                        LocalBookStore provides bookStore,
                    ) {
                        App(systemBackHandler)
                    }
                }
            }
        }
    }
}
