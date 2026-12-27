package read.book.bookie.shared.data.auth

import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.auth.clearAuthTokens
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import read.book.bookie.shared.data.network.ApiConfig
import read.book.bookie.shared.data.network.apiHttpClient
import read.book.bookie.shared.data.network.plainHttpClient
import read.book.bookie.shared.domain.auth.AppleSignInProvider
import read.book.bookie.shared.domain.auth.AppleSignInResult
import read.book.bookie.shared.domain.auth.SignInResult
import read.book.bookie.shared.domain.common.DataError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAuthRepositoryTest {
    private val requests = mutableListOf<String>()
    private var appleBody = ""
    private var appleStatus = HttpStatusCode.OK
    private var accepted = setOf("Bearer dev", "Bearer apple")
    private var hashedNonce = ""
    private var credential: AppleSignInResult = AppleSignInResult.Success("jwt", "code", "김북이")

    private val engine =
        MockEngine { request ->
            val path = request.url.encodedPath
            val auth = request.headers[HttpHeaders.Authorization]
            requests += "$path ${auth.orEmpty()}".trim()
            val json = headersOf(HttpHeaders.ContentType, "application/json")

            fun tokens(name: String) = """{"access_token":"$name","refresh_token":"$name-refresh"}"""
            when (path) {
                "/v1/auth/dev" -> respond(tokens("dev"), headers = json)

                "/v1/auth/apple" -> {
                    appleBody = request.body.toByteArray().decodeToString()
                    respond(if (appleStatus == HttpStatusCode.OK) tokens("apple") else "", appleStatus, json)
                }

                "/v1/auth/refresh" -> respond("", HttpStatusCode.Unauthorized)

                else -> respond("", if (auth in accepted) HttpStatusCode.OK else HttpStatusCode.Unauthorized)
            }
        }
    private val settings = MapSettings()
    private val config = ApiConfig(baseUrl = "https://api.test/", devUserName = "dev")
    private val authApi = AuthApi(plainHttpClient(config, engine))
    private val session = AuthSession(authApi, DevAuthenticator(authApi, config), SettingsTokenStore(settings))
    private val client = apiHttpClient(config, session, engine)
    private val repository =
        DefaultAuthRepository(
            api = authApi,
            session = session,
            appleSignIn =
                AppleSignInProvider {
                    hashedNonce = it
                    credential
                },
            clearCachedTokens = { client.clearAuthTokens() },
        )

    @Test
    fun `nonce 해시는 SHA-256 hex다`() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", AppleNonce("abc").hashed)
    }

    @Test
    fun `Apple에는 해시를 서버에는 원본 nonce를 보낸다`() = runTest {
        assertEquals(SignInResult.SignedIn, repository.signInWithApple())
        val body = Json.parseToJsonElement(appleBody).jsonObject.mapValues { it.value.jsonPrimitive.content }
        assertEquals(setOf("id_token", "nonce", "name", "authorization_code"), body.keys)
        assertEquals(listOf("jwt", "김북이", "code"), listOf(body["id_token"], body["name"], body["authorization_code"]))
        assertEquals(hashedNonce, AppleNonce(body.getValue("nonce")).hashed)
        assertTrue(repository.isSignedIn())
    }

    @Test
    fun `두 번째 로그인처럼 이름이 없으면 보내지 않는다`() = runTest {
        credential = AppleSignInResult.Success("jwt", null, null)
        repository.signInWithApple()
        assertEquals(setOf("id_token", "nonce"), Json.parseToJsonElement(appleBody).jsonObject.keys)
    }

    @Test
    fun `둘러보다가 로그인하면 다음 요청부터 새 계정으로 보낸다`() = runTest {
        client.get("v1/me")
        assertFalse(repository.isSignedIn())
        repository.signInWithApple()
        client.get("v1/me")
        assertEquals(listOf("/v1/me Bearer dev", "/v1/me Bearer apple"), requests.filter { it.startsWith("/v1/me") })
    }

    @Test
    fun `취소하거나 서버가 거절하면 로그인하지 않는다`() = runTest {
        credential = AppleSignInResult.Canceled
        assertEquals(SignInResult.Canceled, repository.signInWithApple())
        credential = AppleSignInResult.Success("jwt", null, null)
        appleStatus = HttpStatusCode.ServiceUnavailable
        assertEquals(503, assertFailsWith<DataError.Http> { repository.signInWithApple() }.status)
        assertFalse(repository.isSignedIn())
        assertNull(settings.getStringOrNull("auth.accessToken"))
    }

    @Test
    fun `로그인이 만료되면 개발 계정으로 바꾸지 않고 알린다`() = runTest {
        repository.signInWithApple()
        accepted = emptySet()
        val expired = async(UnconfinedTestDispatcher(testScheduler)) { repository.sessionExpired.first() }
        assertFailsWith<DataError.Http> { client.get("v1/me") }
        expired.await()
        assertFalse(repository.isSignedIn())
        assertFailsWith<DataError.Http> { client.get("v1/me") }
        assertTrue(requests.none { it.startsWith("/v1/auth/dev") })
    }

    @Test
    fun `만료된 뒤 둘러보기를 고르면 개발 계정으로 시작한다`() = runTest {
        repository.signInWithApple()
        accepted = setOf("Bearer dev")
        assertFailsWith<DataError.Http> { client.get("v1/me") }
        repository.continueAsGuest()
        assertEquals(HttpStatusCode.OK, client.get("v1/me").status)
        assertFalse(repository.isSignedIn())
    }
}
