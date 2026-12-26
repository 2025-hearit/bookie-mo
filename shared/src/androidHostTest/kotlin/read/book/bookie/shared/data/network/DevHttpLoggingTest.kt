package read.book.bookie.shared.data.network

import okhttp3.HttpUrl.Companion.toHttpUrl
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

class DevHttpLoggingTest {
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
    fun `인증 본문은 기록하지 않고 외부 호스트의 요청은 건너뛴다`() {
        val authRequest =
            Request
                .Builder()
                .url("https://api.test/v1/auth/refresh")
                .post("""{"refresh_token":"hidden-request"}""".toRequestBody(jsonType))
                .build()
        val body = """{"access_token":"hidden-response"}"""

        val authLog = call(authRequest, body)
        val otherHost =
            Request.Builder().url("https://files.test/v1/conversations?signature=hidden").build()

        assertContains(authLog, "<-- 200 POST /v1/auth/refresh")
        assertFalse(authLog.contains("hidden"))
        assertFalse(authLog.contains("body"))
        assertTrue(call(otherHost, body).isEmpty())
    }

    private fun call(
        request: Request,
        responseBody: String,
    ): String {
        val logs = mutableListOf<String>()
        val client =
            OkHttpClient
                .Builder()
                .addInterceptor(
                    DevHttpLoggingInterceptor(
                        "https://api.test/".toHttpUrl(),
                        logs::add,
                    ),
                ).addInterceptor { chain ->
                    Response
                        .Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(responseBody.toResponseBody(jsonType))
                        .build()
                }.build()

        client.newCall(request).execute().use { response ->
            assertEquals(responseBody, response.body.string())
        }
        return logs.joinToString("\n")
    }

    private val jsonType = "application/json".toMediaType()
}
