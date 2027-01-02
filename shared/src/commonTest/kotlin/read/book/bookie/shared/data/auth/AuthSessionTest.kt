package read.book.bookie.shared.data.auth

import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import read.book.bookie.shared.data.network.ApiConfig
import read.book.bookie.shared.data.network.apiHttpClient
import read.book.bookie.shared.data.network.plainHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AuthSessionTest {
    private val config = ApiConfig("https://bookie.test/", "test")
    private val store = SettingsTokenStore(MapSettings())
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun `Google 로그인 토큰으로 요청하고 갱신된 토큰으로 로그아웃한다`() =
        runTest {
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/v1/auth/google" -> {
                            assertEquals(
                                """{"id_token":"google-token"}""",
                                request.body.toByteArray().decodeToString(),
                            )
                            respond(tokens("initial"), headers = jsonHeaders)
                        }

                        "/v1/auth/refresh" -> {
                            assertEquals(
                                30_000L,
                                request.getCapabilityOrNull(HttpTimeoutCapability)?.socketTimeoutMillis,
                            )
                            assertEquals(
                                """{"refresh_token":"initial-refresh"}""",
                                request.body.toByteArray().decodeToString(),
                            )
                            respond(tokens("rotated"), headers = jsonHeaders)
                        }

                        "/v1/auth/logout" -> {
                            assertEquals(
                                """{"refresh_token":"rotated-refresh"}""",
                                request.body.toByteArray().decodeToString(),
                            )
                            assertNull(request.headers[HttpHeaders.Authorization])
                            respond("")
                        }

                        "/v1/me" -> {
                            when (request.headers[HttpHeaders.Authorization]) {
                                "Bearer rotated-access" -> respond("")
                                else -> respondError(HttpStatusCode.Unauthorized)
                            }
                        }

                        else -> {
                            error("Unexpected path ${request.url.encodedPath}")
                        }
                    }
                }
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                apiHttpClient(config, session, engine).use { api ->
                    assertNull(session.getOrRestoreCredentials())
                    session.signInWithGoogle("google-token")
                    val signedInSession = assertIs<AuthStatus.SignedIn>(session.status.value)
                    assertEquals("bookie-user", signedInSession.accountId)
                    val readerScope = signedInSession.readerWorkScope()
                    assertEquals(HttpStatusCode.OK, api.get("v1/me").status)
                    assertSame(signedInSession, session.status.value)
                    assertTrue(readerScope.isActive)
                    assertEquals(
                        Tokens("rotated-access", "rotated-refresh", "bookie-user"),
                        store.load(),
                    )
                    val restored =
                        AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                    assertEquals(
                        "bookie-user",
                        restored.getOrRestoreCredentials()?.signedInSession?.accountId,
                    )

                    val revocation = assertNotNull(session.signOut())
                    assertFalse(readerScope.isActive)
                    assertNull(store.load())
                    assertEquals(AuthStatus.SignedOut, session.status.value)
                    revocation.join()
                    assertFailsWith<ClientRequestException> { api.get("v1/me") }
                    val meHeaders =
                        engine.requestHistory
                            .filter { it.url.encodedPath == "/v1/me" }
                            .map { it.headers[HttpHeaders.Authorization] }
                    assertEquals(
                        listOf("Bearer initial-access", "Bearer rotated-access", null),
                        meHeaders,
                    )
                }
            }
        }

    @Test
    fun `Apple 로그인은 서버에 원본 nonce를 보내고 계정을 저장한다`() =
        runTest {
            val nonce = AppleNonce("abc")
            assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", nonce.hashed)
            val engine =
                MockEngine { request ->
                    assertEquals("/v1/auth/apple", request.url.encodedPath)
                    assertEquals(
                        """{"id_token":"apple-token","nonce":"abc","name":"홍길동","authorization_code":"apple-code"}""",
                        request.body.toByteArray().decodeToString(),
                    )
                    respond(tokens("apple"), headers = jsonHeaders)
                }
            plainHttpClient(config, engine).use { plain ->
                val session = AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)

                session.signInWithApple(AppleCredential("apple-token", "apple-code", "홍길동"), nonce)

                assertEquals("bookie-user", assertIs<AuthStatus.SignedIn>(session.status.value).accountId)
                assertEquals(Tokens("apple-access", "apple-refresh", "bookie-user"), store.load())
            }
        }

    @Test
    fun `서버가 Apple 로그인을 거절하면 로그인하지 않은 상태로 남는다`() =
        runTest {
            val engine = MockEngine { respondError(HttpStatusCode.Unauthorized) }
            plainHttpClient(config, engine).use { plain ->
                val session = AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                assertNull(session.getOrRestoreCredentials())

                assertFailsWith<ClientRequestException> {
                    session.signInWithApple(AppleCredential("apple-token", null, null), AppleNonce.create())
                }

                assertEquals(AuthStatus.SignedOut, session.status.value)
                assertNull(store.load())
            }
        }

    @Test
    fun `nonce는 로그인할 때마다 다르다`() {
        assertNotEquals(AppleNonce.create().raw, AppleNonce.create().raw)
    }

    @Test
    fun `서버에 연결할 수 없어도 로컬 세션을 먼저 지우고 앱을 다시 열면 복원하지 않는다`() =
        runTest {
            store.save(Tokens("old-access", "old-refresh", "old-user"))
            val revoking = CompletableDeferred<Unit>()
            val disconnect = CompletableDeferred<Unit>()
            val engine =
                MockEngine { request ->
                    assertEquals("/v1/auth/logout", request.url.encodedPath)
                    revoking.complete(Unit)
                    disconnect.await()
                    throw IOException("offline")
                }
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                assertNotNull(session.getOrRestoreCredentials())

                val revocation = assertNotNull(session.signOut())
                revoking.await()
                assertEquals(AuthStatus.SignedOut, session.status.value)
                assertNull(store.load())
                assertNull(
                    AuthSession(
                        AuthApi(plain),
                        null,
                        store,
                        revocationScope = backgroundScope,
                    ).getOrRestoreCredentials(),
                )

                disconnect.complete(Unit)
                revocation.join()
                assertFalse(revocation.isCancelled)
                assertEquals(AuthStatus.SignedOut, session.status.value)
            }
        }

    @Test
    fun `로그아웃 중 화면 스코프가 취소되어도 서버 토큰 폐기를 마친다`() =
        runTest {
            store.save(Tokens("old-access", "old-refresh", "old-user"))
            val revoking = CompletableDeferred<Unit>()
            val finishRevocation = CompletableDeferred<Unit>()
            val engine =
                MockEngine { request ->
                    assertEquals("/v1/auth/logout", request.url.encodedPath)
                    revoking.complete(Unit)
                    finishRevocation.await()
                    respond("", HttpStatusCode.NoContent)
                }
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                assertNotNull(session.getOrRestoreCredentials())
                val revocation = CompletableDeferred<Job>()
                val screen =
                    launch {
                        revocation.complete(checkNotNull(session.signOut()))
                        awaitCancellation()
                    }

                revoking.await()
                screen.cancelAndJoin()
                assertNull(store.load())

                finishRevocation.complete(Unit)
                val request = revocation.await()
                request.join()
                assertFalse(request.isCancelled)
            }
        }

    @Test
    fun `같은 로그인에서 동시 갱신 요청이 발생하면 토큰을 한 번만 교체한다`() =
        runTest {
            val refreshing = CompletableDeferred<Unit>()
            val completeRefresh = CompletableDeferred<Unit>()
            store.save(Tokens("old-access", "old-refresh"))
            val engine =
                MockEngine {
                    refreshing.complete(Unit)
                    completeRefresh.await()
                    respond(tokens("new"), headers = jsonHeaders)
                }
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                val expired = assertNotNull(session.getOrRestoreCredentials())
                val first = async { session.refreshAfterUnauthorized(expired) }
                refreshing.await()
                val second = async { session.refreshAfterUnauthorized(expired) }
                completeRefresh.complete(Unit)

                assertSame(first.await(), second.await())
                assertEquals(1, engine.requestHistory.size)
                assertEquals(Tokens("new-access", "new-refresh"), store.load())
            }
        }

    @Test
    fun `갱신 토큰을 저장하지 못해도 요청은 새 토큰으로 재시도하고 다음 요청에서 다시 저장한다`() =
        runTest {
            store.save(Tokens("old-access", "old-refresh", "bookie-user"))
            var storageUnavailable = true
            val flakyStore =
                object : TokenStore by store {
                    override fun save(tokens: Tokens) {
                        if (storageUnavailable) throw IOException("Token storage unavailable")
                        store.save(tokens)
                    }
                }
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/v1/auth/refresh" -> {
                            respond(tokens("new"), headers = jsonHeaders)
                        }

                        "/v1/me" -> {
                            if (request.headers[HttpHeaders.Authorization] == "Bearer new-access") {
                                respond("")
                            } else {
                                respondError(HttpStatusCode.Unauthorized)
                            }
                        }

                        else -> {
                            error("Unexpected path ${request.url.encodedPath}")
                        }
                    }
                }
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), null, flakyStore, revocationScope = backgroundScope)
                val originalSession =
                    assertNotNull(session.getOrRestoreCredentials()).signedInSession
                apiHttpClient(config, session, engine).use { api ->
                    assertEquals(HttpStatusCode.OK, api.get("v1/me").status)
                    assertSame(originalSession, session.status.value)
                    assertNull(store.load())
                    assertEquals(HttpStatusCode.OK, api.get("v1/me").status)

                    storageUnavailable = false
                    assertEquals(HttpStatusCode.OK, api.get("v1/me").status)
                    assertEquals(Tokens("new-access", "new-refresh", "bookie-user"), store.load())
                    assertEquals(
                        1,
                        engine.requestHistory.count { it.url.encodedPath == "/v1/auth/refresh" },
                    )
                }
            }
        }

    @Test
    fun `갱신이 거절되면 세션을 비우고 이전 요청으로 새 계정을 갱신하지 않는다`() =
        runTest {
            store.save(Tokens("expired-access", "expired-refresh", "old-user"))
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/v1/auth/refresh" -> respondError(HttpStatusCode.Unauthorized)
                        "/v1/auth/google" -> respond(tokens("next-login"), headers = jsonHeaders)
                        else -> error("Unexpected path ${request.url.encodedPath}")
                    }
                }
            plainHttpClient(config, engine).use { plain ->
                val session =
                    AuthSession(AuthApi(plain), null, store, revocationScope = backgroundScope)
                val expired = assertNotNull(session.getOrRestoreCredentials())
                assertNull(session.refreshAfterUnauthorized(expired))
                assertEquals(AuthStatus.SignedOut, session.status.value)
                assertNull(store.load())
                session.signInWithGoogle("new-google-token")
                assertNull(session.refreshAfterUnauthorized(expired))
                assertEquals(2, engine.requestHistory.size)
                assertEquals(
                    Tokens("next-login-access", "next-login-refresh", "bookie-user"),
                    store.load(),
                )
            }
        }

    private fun tokens(prefix: String) =
        """{"access_token":"$prefix-access","refresh_token":"$prefix-refresh","user":{"id":"bookie-user"}}"""
}
