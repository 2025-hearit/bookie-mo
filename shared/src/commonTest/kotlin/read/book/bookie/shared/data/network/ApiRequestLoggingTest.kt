package read.book.bookie.shared.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.readLine
import io.ktor.utils.io.writeStringUtf8
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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
                        """{"status":401,"detail":"wrong audience private-google private@example.test eyJdummy.aGlkZGVu.c2ln"}""",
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
            assertContains(log, "\"detail\": \"wrong audience *** *** ***\"")
            assertFalse(log.contains("private"))
            assertFalse(log.contains("eyJdummy"))
        }

    @Test
    fun `Bookie API 본문을 기록하고 헤더와 외부 URL은 건너뛴다`() =
        runTest {
            val logs = mutableListOf<String>()
            val engine =
                MockEngine { request ->
                    if (request.url.host == "api.test") {
                        respond("debug response", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.ContentType, "text/plain"))
                    } else {
                        respond("external response", headers = headersOf(HttpHeaders.ContentType, "text/plain"))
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
                        setBody("debug conversation")
                    }
                }
                client.get("https://files.test/v1/chapters?signature=private-signature")
            }

            assertEquals("BookieHttp --> POST /v1/conversations/test-id/messages", logs[0])
            assertTrue(
                logs.any { Regex("""BookieHttp <-- 401 POST /v1/conversations/test-id/messages \(\d+ms\)""").matches(it) },
            )
            val log = logs.joinToString("\n")
            assertContains(log, "debug conversation")
            assertContains(log, "debug response")
            assertFalse(log.contains("private-"))
            assertFalse(log.contains("external"))
        }

    @Test
    fun `한 줄짜리 JSON 응답을 로그에서만 여러 줄로 펼친다`() =
        runTest {
            val logs = mutableListOf<String>()
            val response = """{"messages":[{"text":"안녕"}],"has_more":false}"""
            val engine =
                MockEngine {
                    respond(response, headers = headersOf(HttpHeaders.ContentType, "application/json; charset=utf-8"))
                }
            val factory: HttpClientFactory = { _, configure -> HttpClient(engine, configure) }
            plainHttpClient(
                ApiConfig("https://api.test/", "test"),
                factory = factory.withApiRequestLogging(logs::add),
            ).use { client ->
                assertEquals(response, client.get("v1/conversations/test-id/messages").bodyAsText())
            }

            val body = logs.dropWhile { it != "BookieHttp <-- GET /v1/conversations/test-id/messages body" }.drop(1)
            assertEquals("BookieHttp {", body.first())
            assertContains(body, "BookieHttp     \"messages\": [")
            assertContains(body, "BookieHttp             \"text\": \"안녕\"")
            assertEquals("BookieHttp }", body.last())
        }

    @Test
    fun `응답의 중첩된 서명 URL 쿼리를 로그에서만 가린다`() =
        runTest {
            val logs = mutableListOf<String>()
            val response = """{"chapters":[{"url":"https://files.test/chapter?X-Goog-Signature=private-value&expires=123"}]}"""
            val engine =
                MockEngine { respond(response, headers = headersOf(HttpHeaders.ContentType, "application/json")) }
            val factory: HttpClientFactory = { _, configure -> HttpClient(engine, configure) }
            plainHttpClient(
                ApiConfig("https://api.test/", "test"),
                factory = factory.withApiRequestLogging(logs::add),
            ).use { client ->
                assertEquals(response, client.get("v1/books/demian").bodyAsText())
            }

            val log = logs.joinToString("\n")
            assertContains(log, "\"url\": \"https://files.test/chapter?***\"")
            assertFalse(log.contains("private-value"))
            assertFalse(log.contains("expires=123"))
        }

    @Test
    fun `SSE 본문을 스트림이 끝나기 전에도 기록하고 호출자에게 전달한다`() =
        runTest {
            val stream = ByteChannel(autoFlush = true)
            val firstLine = """data: {"phase":"thinking"}"""
            val logged = CompletableDeferred<Unit>()
            val engine =
                MockEngine {
                    respond(stream, headers = headersOf(HttpHeaders.ContentType, "text/event-stream"))
                }
            val factory: HttpClientFactory = { _, configure -> HttpClient(engine, configure) }
            val config = ApiConfig("https://api.test/", "test")

            plainHttpClient(
                config,
                factory = factory.withApiRequestLogging { if (it == "BookieHttp     \"phase\": \"thinking\"") logged.complete(Unit) },
            ).use { client ->
                val writer =
                    launch {
                        stream.writeStringUtf8("$firstLine\n")
                        logged.await()
                        stream.writeStringUtf8("event: done\n")
                        stream.flushAndClose()
                    }
                try {
                    withContext(Dispatchers.Default) {
                        withTimeout(5_000) {
                            client.preparePost("v1/conversations/test-id/messages").execute { response ->
                                val body = response.bodyAsChannel()
                                assertEquals(firstLine, body.readLine())
                                assertEquals("event: done", body.readLine())
                            }
                        }
                    }
                } finally {
                    writer.cancel()
                }
            }
        }
}
