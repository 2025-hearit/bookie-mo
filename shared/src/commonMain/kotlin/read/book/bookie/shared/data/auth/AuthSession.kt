package read.book.bookie.shared.data.auth

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
    class SignedIn(
        val accountId: String?,
    ) : AuthStatus {
        // 화면을 닫아도 읽기 위치와 메모 업로드는 이어가되, 로그인 세션을 넘기지 않는다.
        private val readerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        fun readerWorkScope(): CoroutineScope = readerScope

        fun cancelReaderWork() = readerScope.cancel()
    }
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
    // DI에서 앱마다 한 세션을 공유하므로 토큰 폐기는 Activity의 수명과 독립적이다.
    private val revocationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val mutex = Mutex()
    private var credentials: SessionCredentials? = null
    private var refreshedTokensNeedSaving = false
    private val _status = MutableStateFlow<AuthStatus>(AuthStatus.Restoring)
    val status = _status.asStateFlow()

    /** 첫 호출에서 저장된 세션을 복원한다. 개발용 로그인 환경이면 저장된 세션이 없을 때 토큰을 발급받는다. */
    suspend fun getOrRestoreCredentials(): SessionCredentials? =
        mutex.withLock {
            if (_status.value == AuthStatus.Restoring) {
                credentials =
                    withContext(Dispatchers.IO) { tokenStore.load() }?.let { SessionCredentials(it) }
                _status.value = credentials?.signedInSession ?: AuthStatus.SignedOut
            }
            val current = credentials ?: return@withLock signInForDevelopment()
            if (refreshedTokensNeedSaving) persistRefreshedTokens(current.tokens)
            current
        }

    suspend fun signInWithGoogle(idToken: String) = signIn { authApi.exchangeGoogleIdToken(idToken) }

    /** @param nonce Apple에 해시로 보낸 [AppleNonce]. 서버에는 원본을 보낸다. */
    suspend fun signInWithApple(
        credential: AppleCredential,
        nonce: AppleNonce,
    ) = signIn {
        authApi.exchangeAppleIdToken(
            AppleLoginRequest(
                idToken = credential.identityToken,
                nonce = nonce.raw,
                name = credential.fullName,
                authorizationCode = credential.authorizationCode,
            ),
        )
    }

    private suspend fun signIn(exchangeIdToken: suspend () -> TokenResponse) {
        mutex.withLock {
            val tokens = exchangeIdToken().toTokens()
            check(!tokens.accountId.isNullOrBlank()) { "Sign-in did not return a Bookie account ID" }
            saveCredentials(SessionCredentials(tokens))
        }
    }

    /** 401을 받은 요청의 세션만 갱신한다. 요청이 취소되어도 서버가 교체한 refresh token은 저장해야 한다. */
    suspend fun refreshAfterUnauthorized(rejectedCredentials: SessionCredentials): SessionCredentials? =
        withContext(NonCancellable) {
            mutex.withLock {
                val current = credentials ?: return@withLock null
                if (current.signedInSession !== rejectedCredentials.signedInSession) return@withLock null
                // 같은 로그인에서 다른 요청이 먼저 갱신했다면 저장된 토큰을 재사용한다.
                if (current !== rejectedCredentials) return@withLock current

                try {
                    val refreshedTokens =
                        authApi.refreshTokens(current.tokens.refreshToken).toTokens()
                    val accountId = current.tokens.accountId
                    if (accountId != null && refreshedTokens.accountId != null && accountId != refreshedTokens.accountId) {
                        clearCredentials()
                        return@withLock null
                    }
                    val refreshed =
                        SessionCredentials(
                            refreshedTokens.copy(accountId = accountId),
                            current.signedInSession,
                        )
                    // 서버가 이전 토큰을 이미 폐기했으므로 기기 저장 결과와 관계없이 새 토큰부터 사용한다.
                    credentials = refreshed
                    persistRefreshedTokens(refreshed.tokens)
                    refreshed
                } catch (error: ClientRequestException) {
                    if (error.response.status != HttpStatusCode.Unauthorized) throw error
                    clearCredentials()
                    signInForDevelopment()
                }
            }
        }

    /** 기기의 세션을 먼저 지우고, 앱 수명의 스코프에 서버 토큰 폐기를 맡긴다. */
    suspend fun signOut(): Job? =
        withContext(NonCancellable) {
            // 화면이 사라져도 로컬 삭제와 원격 폐기 예약 사이에서 취소되지 않도록 함께 처리한다.
            val refreshToken =
                mutex.withLock {
                    val token = credentials?.tokens?.refreshToken ?: return@withLock null
                    clearCredentials()
                    token
                } ?: return@withContext null

            revocationScope.launch {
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

    private suspend fun persistRefreshedTokens(tokens: Tokens) {
        refreshedTokensNeedSaving =
            withContext(NonCancellable + Dispatchers.IO) {
                try {
                    tokenStore.save(tokens)
                    false
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    try {
                        // 앱 재시작 시 이미 교체된 refresh token을 다시 쓰지 않도록 이전 저장본을 제거한다.
                        tokenStore.clear()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        // 삭제도 실패했으면 메모리 세션을 유지하고 다음 요청에서 다시 저장한다.
                    }
                    true
                }
            }
    }

    private suspend fun saveCredentials(newCredentials: SessionCredentials): SessionCredentials =
        withContext(NonCancellable) {
            withContext(Dispatchers.IO) { tokenStore.save(newCredentials.tokens) }
            credentials
                ?.signedInSession
                ?.takeIf { it !== newCredentials.signedInSession }
                ?.cancelReaderWork()
            credentials = newCredentials
            refreshedTokensNeedSaving = false
            _status.value = newCredentials.signedInSession
            newCredentials
        }

    private suspend fun clearCredentials() {
        withContext(Dispatchers.IO) { tokenStore.clear() }
        credentials?.signedInSession?.cancelReaderWork()
        credentials = null
        refreshedTokensNeedSaving = false
        _status.value = AuthStatus.SignedOut
    }
}
