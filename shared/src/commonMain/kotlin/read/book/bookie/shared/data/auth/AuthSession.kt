package read.book.bookie.shared.data.auth

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

@Stable
internal sealed interface AuthStatus {
    data object Restoring : AuthStatus

    data object SignedOut : AuthStatus

    @Immutable
    class SignedIn(val accountId: String?) : AuthStatus
}

/** 토큰 갱신은 [signedInSession]을 유지하고, 새 로그인은 같은 계정이어도 새 인스턴스를 사용한다. */
internal class SessionCredentials(
    val tokens: Tokens,
    val signedInSession: AuthStatus.SignedIn = AuthStatus.SignedIn(tokens.accountId),
)

internal class AuthSession(
    private val authApi: AuthApi,
    private val developmentSignIn: DevelopmentSignIn?,
    private val tokenStore: TokenStore,
) {
    private val mutex = Mutex()
    private var credentials: SessionCredentials? = null
    private val _status = MutableStateFlow<AuthStatus>(AuthStatus.Restoring)
    val status = _status.asStateFlow()

    /** 저장된 토큰은 첫 호출에서 복원한다. 개발용 로그인 환경에서는 필요할 때 새 토큰을 발급받는다. */
    suspend fun loadCredentials(): SessionCredentials? =
        mutex.withLock {
            if (_status.value == AuthStatus.Restoring) {
                credentials =
                    withContext(Dispatchers.IO) { tokenStore.load() }?.let { SessionCredentials(it) }
                _status.value = credentials?.signedInSession ?: AuthStatus.SignedOut
            }
            credentials ?: signInForDevelopment()
        }

    suspend fun signInWithGoogle(idToken: String) {
        mutex.withLock {
            val tokens = authApi.exchangeGoogleIdToken(idToken).toTokens()
            check(!tokens.accountId.isNullOrBlank()) { "Google sign-in did not return a Bookie account ID" }
            saveCredentials(SessionCredentials(tokens))
        }
    }

    /** 서버가 refresh token을 교체하면 원래 요청이 취소돼도 새 토큰까지 저장한다. */
    suspend fun refreshCredentials(rejectedCredentials: SessionCredentials): SessionCredentials? =
        withContext(NonCancellable) {
            mutex.withLock {
                val current = credentials ?: return@withLock null
                if (current.signedInSession !== rejectedCredentials.signedInSession) return@withLock null
                // 같은 로그인에서 다른 요청이 먼저 갱신했다면 저장된 토큰을 재사용한다.
                if (current !== rejectedCredentials) return@withLock current

                try {
                    val refreshedTokens = authApi.refreshTokens(current.tokens.refreshToken).toTokens()
                    val accountId = current.tokens.accountId
                    if (accountId != null && refreshedTokens.accountId != null && accountId != refreshedTokens.accountId) {
                        clearCredentials()
                        return@withLock null
                    }
                    saveCredentials(
                        SessionCredentials(
                            refreshedTokens.copy(accountId = accountId),
                            current.signedInSession,
                        ),
                    )
                } catch (error: ClientRequestException) {
                    if (error.response.status != HttpStatusCode.Unauthorized) throw error
                    clearCredentials()
                    signInForDevelopment()
                }
            }
        }

    /** 기기의 로그인 세션을 먼저 끝내고, 서버 토큰 폐기 작업을 반환한다. */
    suspend fun signOut(revocationScope: CoroutineScope): Job? {
        val refreshToken =
            withContext(NonCancellable) {
                mutex.withLock {
                    val token = credentials?.tokens?.refreshToken ?: return@withLock null
                    clearCredentials()
                    token
                }
            } ?: return null

        return revocationScope.launch {
            try {
                authApi.revokeRefreshToken(refreshToken)
            } catch (_: ResponseException) {
                // 서버가 폐기를 확인하지 않아도 로컬 세션은 복원하지 않는다.
            } catch (_: IOException) {
                // 오프라인에서도 로컬 로그아웃은 완료된다.
            }
        }
    }

    private suspend fun signInForDevelopment(): SessionCredentials? =
        developmentSignIn?.signIn()?.let { saveCredentials(SessionCredentials(it)) }

    private suspend fun saveCredentials(newCredentials: SessionCredentials): SessionCredentials =
        withContext(NonCancellable) {
            withContext(Dispatchers.IO) { tokenStore.save(newCredentials.tokens) }
            credentials = newCredentials
            _status.value = newCredentials.signedInSession
            newCredentials
        }

    private suspend fun clearCredentials() {
        withContext(Dispatchers.IO) { tokenStore.clear() }
        credentials = null
        _status.value = AuthStatus.SignedOut
    }
}
