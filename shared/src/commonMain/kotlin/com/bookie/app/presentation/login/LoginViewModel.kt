package com.bookie.app.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookie.app.data.account.AppleNonce
import com.bookie.app.domain.auth.AppleSignInProvider
import com.bookie.app.domain.auth.AppleSignInResult
import com.bookie.app.domain.auth.AuthError
import com.bookie.app.domain.auth.AuthRepository
import com.bookie.app.domain.auth.GoogleIdTokenProvider
import com.bookie.app.domain.auth.GoogleIdTokenResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class LoginUiState(
    val loading: Boolean = false,
    val error: LoginError? = null,
)

/** 화면에 보여 줄 실패. 문구는 화면이 고른다. */
internal enum class LoginError {
    NoGoogleAccount,
    Canceled,
    GoogleUnavailable,
    AppleUnavailable,
    NotConfigured,
    Network,
    Rejected,
    DevLoginDisabled,
    ServerUnavailable,
    SessionExpired,
    Unknown,
}

/**
 * 로그인 화면. 성공하면 [AuthRepository.authState] 가 바뀌어 화면이 홈으로 넘어가므로 여기서는 이동하지 않는다.
 *
 * @param sessionExpired 갱신이 거절돼 로그인 화면으로 왔으면 true. 처음부터 안내를 보여 준다.
 * @param newAppleNonce Apple 로그인마다 새 nonce 를 만든다. 테스트에서 바꾼다
 */
internal class LoginViewModel(
    private val repository: AuthRepository,
    sessionExpired: Boolean = false,
    private val newAppleNonce: () -> AppleNonce = { AppleNonce.create() },
) : ViewModel() {
    private val state = MutableStateFlow(LoginUiState(error = LoginError.SessionExpired.takeIf { sessionExpired }))
    val uiState: StateFlow<LoginUiState> = state.asStateFlow()

    /**
     * [provider] 는 Activity 를 잡고 있어 생성자로 받지 않고 누를 때마다 받는다.
     */
    fun signInWithGoogle(provider: GoogleIdTokenProvider) {
        launchSignIn(dev = false) {
            when (val result = provider.requestIdToken()) {
                is GoogleIdTokenResult.Success -> {
                    repository.signInWithGoogle(result.idToken)
                    null
                }

                GoogleIdTokenResult.Canceled -> {
                    LoginError.Canceled
                }

                GoogleIdTokenResult.NoAccount -> {
                    LoginError.NoGoogleAccount
                }

                GoogleIdTokenResult.NotConfigured -> {
                    LoginError.NotConfigured
                }

                is GoogleIdTokenResult.Failed -> {
                    LoginError.GoogleUnavailable
                }
            }
        }
    }

    /**
     * Apple 에는 nonce 의 SHA-256 hex 를, 백엔드에는 원본을 보낸다. 이름은 첫 로그인 때만 온다.
     */
    fun signInWithApple(provider: AppleSignInProvider) {
        launchSignIn(dev = false) {
            val nonce =
                try {
                    newAppleNonce()
                } catch (_: IllegalStateException) {
                    return@launchSignIn LoginError.AppleUnavailable
                }
            when (val result = provider.requestCredential(nonce.hashed)) {
                is AppleSignInResult.Success -> {
                    repository.signInWithApple(result.identityToken, nonce.raw, result.fullName)
                    null
                }

                AppleSignInResult.Canceled -> {
                    LoginError.Canceled
                }

                is AppleSignInResult.Failed -> {
                    LoginError.AppleUnavailable
                }
            }
        }
    }

    fun signInForDevelopment() {
        launchSignIn(dev = true) {
            repository.signInForDevelopment()
            null
        }
    }

    private fun launchSignIn(
        dev: Boolean,
        block: suspend () -> LoginError?,
    ) {
        if (state.value.loading) return
        state.value = LoginUiState(loading = true)
        viewModelScope.launch {
            val error =
                try {
                    block()
                } catch (e: AuthError) {
                    e.toLoginError(dev)
                }
            state.update { it.copy(loading = false, error = error) }
        }
    }
}

internal fun AuthError.toLoginError(dev: Boolean): LoginError =
    when (this) {
        is AuthError.Network -> LoginError.Network
        is AuthError.Rejected -> if (dev && status == 404) LoginError.DevLoginDisabled else LoginError.Rejected
        is AuthError.ServerUnavailable -> LoginError.ServerUnavailable
        is AuthError.SessionExpired -> LoginError.SessionExpired
        is AuthError.InvalidResponse -> LoginError.Unknown
    }
