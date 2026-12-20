package com.bookie.app.data.account

import com.bookie.app.domain.auth.Account
import com.bookie.app.domain.auth.AuthError
import com.bookie.app.domain.auth.AuthRepository
import com.bookie.app.domain.auth.AuthState
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.coroutines.cancellation.CancellationException

/**
 * @param api 토큰을 붙이지 않는 클라이언트로 만든 API
 * @param createAuthorizedClient 이 저장소를 토큰 출처로 쓰는 클라이언트를 만든다 ([authorizedHttpClient])
 */
internal class DefaultAuthRepository(
    private val api: AuthApi,
    private val storage: TokenStorage,
    private val config: AuthConfig,
    createAuthorizedClient: (BearerTokenSource) -> HttpClient,
) : AuthRepository,
    BearerTokenSource {
    private val state = MutableStateFlow<AuthState>(AuthState.Unknown)
    override val authState: StateFlow<AuthState> = state.asStateFlow()

    /** 저장소 읽기·쓰기와 갱신을 한 줄로 세운다. refresh token 은 한 번만 쓸 수 있어 동시에 갱신하면 안 된다. */
    private val lock = Mutex()

    /** `/v1` API 클라이언트. 다른 저장소(#12 의 책·읽기 위치)도 이 클라이언트를 함께 쓸 수 있다. */
    val authorizedClient: HttpClient by lazy { createAuthorizedClient(this) }

    override suspend fun restore() {
        val session =
            try {
                lock.withLock { storage.read() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 저장소를 열 수 없으면(Keystore 실패 등) 앱이 멈추지 않게 로그아웃 상태로 시작한다.
                null
            }
        state.value = session?.let { AuthState.SignedIn(it.user?.toAccount()) } ?: AuthState.SignedOut()
    }

    override suspend fun signInWithGoogle(idToken: String): Account = signIn { api.google(idToken) }

    override suspend fun signInWithApple(
        identityToken: String,
        rawNonce: String,
        fullName: String?,
    ): Account = signIn { api.apple(identityToken, rawNonce, fullName) }

    override suspend fun signInForDevelopment(): Account = signIn { api.dev(config.devUserName) }

    private suspend fun signIn(request: suspend () -> TokenResponse): Account =
        mapAuthErrors {
            val response = request()
            lock.withLock {
                storage.write(StoredSession(response.accessToken, response.refreshToken, response.user))
            }
            // 이전 로그인의 토큰을 클라이언트가 들고 있지 않게 한다.
            clearCachedBearerTokens()
            response.user.toAccount().also { state.value = AuthState.SignedIn(it) }
        }

    override suspend fun fetchAccount(): Account =
        mapAuthErrors(sessionRequest = true) {
            val user = fetchMe(authorizedClient)
            lock.withLock {
                val current = storage.read() ?: throw AuthError.SessionExpired()
                storage.write(current.copy(user = user))
            }
            user.toAccount().also { state.value = AuthState.SignedIn(it) }
        }

    override suspend fun signOut() {
        val session = lock.withLock { storage.read() }
        try {
            if (session != null) api.logout(session.refreshToken)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 서버에 닿지 않아도 이 기기에서는 로그아웃한다. 남은 refresh token 은 서버에서 만료된다.
        } finally {
            withContext(NonCancellable) {
                lock.withLock { storage.clear() }
                clearCachedBearerTokens()
                state.value = AuthState.SignedOut()
            }
        }
    }

    override suspend fun loadTokens(): StoredSession? = lock.withLock { storage.read() }

    override suspend fun refreshTokens(rejectedRefreshToken: String?): StoredSession? =
        lock.withLock {
            val current = storage.read() ?: return@withLock null
            // 다른 요청이 먼저 갱신했으면 그 토큰을 쓴다.
            if (rejectedRefreshToken != null && current.refreshToken != rejectedRefreshToken) return@withLock current
            try {
                val response = api.refresh(current.refreshToken)
                StoredSession(response.accessToken, response.refreshToken, response.user).also { storage.write(it) }
            } catch (e: ClientRequestException) {
                if (e.response.status != HttpStatusCode.Unauthorized) throw e
                storage.clear()
                state.value = AuthState.SignedOut(expired = true)
                null
            }
        }

    private fun clearCachedBearerTokens() {
        authorizedClient.authProvider<BearerAuthProvider>()?.clearToken()
    }

    /**
     * 통신·파싱 예외를 [AuthError] 로 바꾼다.
     *
     * @param sessionRequest 로그인한 뒤의 요청이면 true. 401 은 갱신까지 거절됐다는 뜻이라 [AuthError.SessionExpired] 가 된다.
     */
    private suspend fun <T> mapAuthErrors(
        sessionRequest: Boolean = false,
        block: suspend () -> T,
    ): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthError) {
            throw e
        } catch (e: IOException) {
            throw AuthError.Network(e)
        } catch (e: ClientRequestException) {
            val status = e.response.status.value
            if (sessionRequest && status == HttpStatusCode.Unauthorized.value) {
                throw AuthError.SessionExpired(e)
            }
            throw AuthError.Rejected(status, e)
        } catch (e: ServerResponseException) {
            throw AuthError.ServerUnavailable(e.response.status.value, e)
        } catch (e: ResponseException) {
            throw AuthError.Rejected(e.response.status.value, e)
        } catch (e: SerializationException) {
            throw AuthError.InvalidResponse(e)
        } catch (e: IllegalStateException) {
            throw AuthError.InvalidResponse(e)
        }
}

internal fun UserDto.toAccount() = Account(id, displayName, email, providers)
