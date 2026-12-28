package read.book.bookie.shared.data.network

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DebugHttpLoggingTest {
    @Test
    fun `API JSON 본문을 읽기 쉽게 기록하고 인증 정보와 서명 URL은 가린다`() {
        val body =
            """{"conversations":[{"id":"test-id","avatar_url":"https://files.test/cover?signature=hidden"}]}"""
        val request =
            Request
                .Builder()
                .url("https://api.test/v1/conversations?token=hidden-query")
                .header("Authorization", "Bearer hidden-header")
                .post("""{"book":"demian","access_token":"hidden-body"}""".toRequestBody(jsonType))
                .build()

        val log = call(request, body)

        assertContains(log, "--> POST /v1/conversations")
        assertContains(log, "<-- 200 POST /v1/conversations")
        assertContains(log, "\n    \"book\": \"demian\"")
        assertContains(log, "\"id\": \"test-id\"")
        assertContains(log, "\"avatar_url\": \"***\"")
        assertContains(log, "\"access_token\": \"***\"")
        assertFalse(log.contains("hidden"))
    }

    @Test
    fun `인증 요청과 성공 응답을 기록할 때 토큰과 사용자 정보는 가린다`() {
        val authRequest =
            Request
                .Builder()
                .url("https://api.test/v1/auth/google")
                .post("""{"id_token":"hidden-request"}""".toRequestBody(jsonType))
                .build()
        val body =
            """
            {
                            "access_token":"hidden-response",
                            "refresh_token":"hidden-refresh",
                            "token_type":"Bearer",
                            "expires_in":1800,
                            "user":{"email":"hidden@example.test","display_name":"hidden-name"}
                        }
            """.trimIndent()

        val authLog = call(authRequest, body)

        assertContains(authLog, "--> POST /v1/auth/google body")
        assertContains(authLog, "<-- 200 POST /v1/auth/google")
        assertContains(authLog, "<-- POST /v1/auth/google body")
        assertContains(authLog, "\"id_token\": \"***\"")
        assertContains(authLog, "\"access_token\": \"***\"")
        assertContains(authLog, "\"refresh_token\": \"***\"")
        assertContains(authLog, "\"user\": \"***\"")
        assertContains(authLog, "\"expires_in\": 1800")
        assertFalse(authLog.contains("hidden"))
    }

    @Test
    fun `인증 오류의 detail을 기록하고 반사된 토큰과 이메일은 가린다`() {
        val request =
            Request
                .Builder()
                .url("https://api.test/v1/auth/google")
                .post("""{"id_token":"hidden-request"}""".toRequestBody(jsonType))
                .build()
        val detail = "이 앱에 발급된 google ID 토큰이 아니에요(aud)"
        val body =
            """{"status":401,"detail":"$detail hidden-request hidden@example.test eyJdummy.aGlkZGVu.c2ln"}"""

        val log =
            call(
                request,
                body,
                status = 401,
                contentType = "application/problem+json".toMediaType(),
            )

        assertContains(log, "<-- 401 POST /v1/auth/google")
        assertContains(log, "\"detail\": \"$detail *** *** ***\"")
        assertFalse(log.contains("hidden"))
        assertFalse(log.contains("eyJdummy"))
    }

    @Test
    fun `외부 호스트의 요청은 건너뛴다`() {
        val otherHost =
            Request.Builder().url("https://files.test/v1/conversations?signature=hidden").build()

        assertTrue(call(otherHost, """{"access_token":"hidden"}""").isEmpty())
    }

    private fun call(
        request: Request,
        responseBody: String,
        status: Int = 200,
        contentType: MediaType = jsonType,
    ): String {
        val logs = mutableListOf<String>()
        val client =
            OkHttpClient
                .Builder()
                .addInterceptor(
                    DebugHttpLoggingInterceptor(
                        "https://api.test/".toHttpUrl(),
                        logs::add,
                    ),
                ).addInterceptor { chain ->
                    Response
                        .Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(status)
                        .message("Mock response")
                        .body(responseBody.toResponseBody(contentType))
                        .build()
                }.build()

        client.newCall(request).execute().use { response ->
            assertEquals(responseBody, response.body.string())
        }
        return logs.joinToString("\n")
    }

    private val jsonType = "application/json".toMediaType()
}
