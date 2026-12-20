package com.bookie.app.data.account

import com.bookie.app.domain.auth.AuthError
import com.bookie.app.domain.auth.AuthState
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultAuthRepositoryTest {
    private val requests = mutableListOf<String>()
    private val bodies = mutableMapOf<String, String>()
    private val authorizations = mutableListOf<String>()

    private fun repository(
        storage: TokenStorage = InMemoryTokenStorage(),
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): DefaultAuthRepository {
        val engine =
            MockEngine { request ->
                val path = request.url.encodedPath
                requests += "${request.method.value} $path"
                (request.body as? OutgoingContent.ByteArrayContent)?.let { bodies[path] = it.bytes().decodeToString() }
                if (path == "/v1/me") authorizations += request.headers[HttpHeaders.Authorization].orEmpty()
                handler(request)
            }
        return createAuthRepository(storage, AuthConfig("https://bookie.test/", "bookie-mo-dev"), engine)
    }

    @Test
    fun googleSignInStoresTokensAndSignsIn() =
        runTest {
            val storage = InMemoryTokenStorage()
            val repository =
                repository(storage) { request ->
                    when (request.url.encodedPath) {
                        "/v1/auth/google" -> json(tokenJson("access-1", "refresh-1"))
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }

            val account = repository.signInWithGoogle("google-id-token")

            assertEquals("u_1", account.id)
            assertEquals("""{"id_token":"google-id-token"}""", bodies["/v1/auth/google"])
            assertEquals(StoredSession("access-1", "refresh-1", USER), storage.read())
            assertEquals(AuthState.SignedIn(account), repository.authState.value)
        }

    @Test
    fun appleSignInSendsRawNonceAndFirstLoginName() =
        runTest {
            val storage = InMemoryTokenStorage()
            val repository =
                repository(storage) { request ->
                    if (request.url.encodedPath == "/v1/auth/apple") json(tokenJson("a", "r")) else respondError(HttpStatusCode.NotFound)
                }

            repository.signInWithApple("apple-id-token", "raw-nonce", "싱클레어")
            assertEquals(
                """{"id_token":"apple-id-token","nonce":"raw-nonce","name":"싱클레어"}""",
                bodies["/v1/auth/apple"],
            )
            assertEquals(StoredSession("a", "r", USER), storage.read())

            // 두 번째 로그인부터 Apple 은 이름을 주지 않는다. 이름은 보내지 않는다
            repository.signInWithApple("apple-id-token-2", "raw-nonce-2", null)
            assertEquals("""{"id_token":"apple-id-token-2","nonce":"raw-nonce-2"}""", bodies["/v1/auth/apple"])
        }

    @Test
    fun devSignInSendsConfiguredName() =
        runTest {
            val repository =
                repository { request ->
                    if (request.url.encodedPath == "/v1/auth/dev") json(tokenJson("a", "r")) else respondError(HttpStatusCode.NotFound)
                }

            repository.signInForDevelopment()

            assertEquals("""{"name":"bookie-mo-dev"}""", bodies["/v1/auth/dev"])
        }

    @Test
    fun expiredAccessTokenIsRefreshedOnceAndRequestRetried() =
        runTest {
            val storage = InMemoryTokenStorage(StoredSession("old-access", "old-refresh", USER))
            val repository =
                repository(storage) { request ->
                    when (request.url.encodedPath) {
                        "/v1/me" -> {
                            if (request.headers[HttpHeaders.Authorization] == "Bearer new-access") {
                                json(USER_JSON)
                            } else {
                                respondError(HttpStatusCode.Unauthorized)
                            }
                        }

                        "/v1/auth/refresh" -> {
                            json(tokenJson("new-access", "new-refresh"))
                        }

                        else -> {
                            respondError(HttpStatusCode.NotFound)
                        }
                    }
                }
            repository.restore()

            val account = repository.fetchAccount()

            assertEquals("u_1", account.id)
            assertEquals(listOf("Bearer old-access", "Bearer new-access"), authorizations)
            assertEquals(1, requests.count { it == "POST /v1/auth/refresh" })
            assertEquals("""{"refresh_token":"old-refresh"}""", bodies["/v1/auth/refresh"])
            assertEquals(StoredSession("new-access", "new-refresh", USER), storage.read())
            assertIs<AuthState.SignedIn>(repository.authState.value)
        }

    @Test
    fun rejectedRefreshSignsOut() =
        runTest {
            val storage = InMemoryTokenStorage(StoredSession("old-access", "used-refresh", USER))
            val repository =
                repository(storage) { request ->
                    when (request.url.encodedPath) {
                        "/v1/me", "/v1/auth/refresh" -> respondError(HttpStatusCode.Unauthorized)
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }
            repository.restore()

            assertFailsWith<AuthError.SessionExpired> { repository.fetchAccount() }

            assertNull(storage.read())
            assertEquals(AuthState.SignedOut(expired = true), repository.authState.value)
            assertEquals(1, requests.count { it == "POST /v1/auth/refresh" })
        }

    @Test
    fun refreshNetworkFailureKeepsSession() =
        runTest {
            val session = StoredSession("old-access", "old-refresh", USER)
            val storage = InMemoryTokenStorage(session)
            val repository =
                repository(storage) { request ->
                    when (request.url.encodedPath) {
                        "/v1/me" -> respondError(HttpStatusCode.Unauthorized)
                        "/v1/auth/refresh" -> throw IOException("offline")
                        else -> respondError(HttpStatusCode.NotFound)
                    }
                }
            repository.restore()

            assertFailsWith<AuthError.Network> { repository.fetchAccount() }

            assertEquals(session, storage.read())
            assertIs<AuthState.SignedIn>(repository.authState.value)
        }

    @Test
    fun loginFailuresMapToAuthErrors() =
        runTest {
            var status = HttpStatusCode.Unauthorized
            val repository = repository { respondError(status) }

            assertIs<AuthError.Rejected>(assertFailsWith<AuthError> { repository.signInWithGoogle("bad") })
            status = HttpStatusCode.ServiceUnavailable
            val unavailable = assertFailsWith<AuthError.ServerUnavailable> { repository.signInWithGoogle("t") }
            assertEquals(503, unavailable.status)
            status = HttpStatusCode.NotFound
            assertEquals(404, assertFailsWith<AuthError.Rejected> { repository.signInForDevelopment() }.status)
        }

    @Test
    fun networkFailureMapsToNetworkError() =
        runTest {
            val repository = repository { throw IOException("offline") }

            assertFailsWith<AuthError.Network> { repository.signInWithGoogle("t") }
            assertEquals(AuthState.Unknown, repository.authState.value)
        }

    @Test
    fun signOutRevokesRefreshTokenAndClearsEvenWhenServerFails() =
        runTest {
            val storage = InMemoryTokenStorage(StoredSession("a", "r", USER))
            val repository = repository(storage) { respondError(HttpStatusCode.ServiceUnavailable) }
            repository.restore()

            repository.signOut()

            assertEquals(listOf("POST /v1/auth/logout"), requests)
            assertEquals("""{"refresh_token":"r"}""", bodies["/v1/auth/logout"])
            assertNull(storage.read())
            assertEquals(AuthState.SignedOut(), repository.authState.value)
        }

    @Test
    fun signInAfterSignOutUsesNewTokens() =
        runTest {
            var access = "first"
            val repository =
                repository { request ->
                    when (request.url.encodedPath) {
                        "/v1/auth/google" -> json(tokenJson(access, "refresh-$access"))
                        "/v1/me" -> json(USER_JSON)
                        else -> respond("", HttpStatusCode.NoContent)
                    }
                }
            repository.signInWithGoogle("t")
            repository.fetchAccount()
            repository.signOut()
            access = "second"
            repository.signInWithGoogle("t")
            repository.fetchAccount()

            assertEquals(listOf("Bearer first", "Bearer second"), authorizations)
        }

    @Test
    fun restoreWithoutSessionIsSignedOut() =
        runTest {
            val repository = repository { respondError(HttpStatusCode.NotFound) }

            repository.restore()

            assertEquals(AuthState.SignedOut(), repository.authState.value)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun unreadableStorageStartsSignedOut() =
        runTest {
            val broken =
                object : TokenStorage {
                    override suspend fun read(): StoredSession = throw IllegalStateException("keystore")

                    override suspend fun write(session: StoredSession) = Unit

                    override suspend fun clear() = Unit
                }
            val repository = repository(broken) { respondError(HttpStatusCode.NotFound) }

            repository.restore()

            assertEquals(AuthState.SignedOut(), repository.authState.value)
        }

    private fun MockRequestHandleScope.json(body: String) =
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))

    private companion object {
        val USER = UserDto(id = "u_1", displayName = "김독자", email = "reader@example.com", providers = listOf("google"))
        const val USER_JSON =
            """{"id":"u_1","display_name":"김독자","email":"reader@example.com","providers":["google"],"created_at":"2026-12-01T00:00:00Z"}"""

        fun tokenJson(
            access: String,
            refresh: String,
        ) = """{"access_token":"$access","refresh_token":"$refresh","token_type":"Bearer","expires_in":900,"user":$USER_JSON}"""
    }
}
