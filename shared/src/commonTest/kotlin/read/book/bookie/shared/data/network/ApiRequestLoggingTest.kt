package read.book.bookie.shared.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import read.book.bookie.shared.data.auth.AuthApi
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApiRequestLoggingTest {
    @Test
    fun `인증 본문은 마스킹하고 원래 응답은 AuthApi에서 읽을 수 있다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine =
                MockEngine {
                    respond(
                        """{"access_token":"private-access","refresh_token":"private-refresh","user":{"id":"private-user"},"expires_in":1800}""",
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val factory: HttpClientFactory = { _, configure -> HttpClient(engine, configure) }
            plainHttpClient(
                ApiConfig("https://api.test/", "test"),
                factory = factory.withApiRequestLogging(logs::add),
            ).use { client ->
                val response = AuthApi(client).exchangeGoogleIdToken("private-google")
                assertEquals("private-access", response.accessToken)
                assertEquals("private-user", response.user?.id)
            }

            val log = logs.joinToString("\n")
            assertContains(log, "BookieHttp --> POST /v1/auth/google body")
            assertContains(log, "BookieHttp <-- POST /v1/auth/google body")
            assertContains(log, "\"id_token\": \"***\"")
            assertContains(log, "\"access_token\": \"***\"")
            assertContains(log, "\"refresh_token\": \"***\"")
            assertContains(log, "\"user\": \"***\"")
            assertContains(log, "\"expires_in\": 1800")
            assertFalse(log.contains("private-"))
        }

    @Test
    fun `인증 오류의 detail에서 요청 토큰과 이메일을 가린다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine =
                MockEngine {
                    respond(
                        """{"status":401,"detail":"wrong audience private-google private@example.test"}""",
                        HttpStatusCode.Unauthorized,
                        headersOf(HttpHeaders.ContentType, "application/problem+json"),
                    )
                }
            val factory: HttpClientFactory = { _, configure -> HttpClient(engine, configure) }
            plainHttpClient(
                ApiConfig("https://api.test/", "test"),
                factory = factory.withApiRequestLogging(logs::add),
            ).use { client ->
                assertFailsWith<ClientRequestException> { AuthApi(client).exchangeGoogleIdToken("private-google") }
            }

            val log = logs.joinToString("\n")
            assertContains(log, "BookieHttp <-- 401 POST /v1/auth/google")
            assertContains(log, "\"detail\": \"wrong audience *** ***\"")
            assertFalse(log.contains("private"))
        }

    @Test
    fun `Bookie API는 메타데이터만 기록하고 외부 URL은 건너뛴다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    if (request.url.host == "api.test") {
                        respond("private response", HttpStatusCode.Unauthorized)
                    } else {
                        respond("external response")
                    }
                }
            val factory: HttpClientFactory = { _, configure -> HttpClient(engine, configure) }
            val config = ApiConfig("https://api.test/", "test")

            plainHttpClient(
                config,
                factory = factory.withApiRequestLogging(logs::add),
            ).use { client ->
                assertFailsWith<ClientRequestException> {
                    client.post("v1/conversations/test-id/messages?token=private-query") {
                        header(HttpHeaders.Authorization, "Bearer private-token")
                        setBody("private conversation")
                    }
                }
                client.get("https://files.test/v1/chapters?signature=private-signature")
            }

            assertEquals(2, logs.size)
            assertEquals("BookieHttp --> POST /v1/conversations/test-id/messages", logs[0])
            assertTrue(
                Regex("""BookieHttp <-- 401 POST /v1/conversations/test-id/messages \(\d+ms\)""").matches(
                    logs[1],
                ),
            )
        }
}
