package read.book.bookie.shared.data.network

import io.ktor.client.call.HttpClientCall
import io.ktor.client.plugins.isSaved
import io.ktor.client.request.HttpSendPipeline
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.io.readByteArray
import kotlin.time.TimeSource

internal fun HttpClientFactory.withApiRequestLogging(log: (String) -> Unit): HttpClientFactory =
    { config, configure ->
        val apiUrl = Url(config.baseUrl)
        this(config, configure).also { client ->
            // 실제 전송마다 기록하므로 401 이후 재시도도 별도 응답으로 보인다.
            client.sendPipeline.intercept(HttpSendPipeline.Monitoring) {
                val url = context.url.build()
                if (url.protocol != apiUrl.protocol || url.host != apiUrl.host ||
                    url.port != apiUrl.port || !url.encodedPath.startsWith("/v1/")
                ) {
                    return@intercept
                }

                val method = context.method.value
                val request = "$method ${url.encodedPath}"
                val logAuthBody = isAuthDiagnosticRequest(method, url.encodedPath)
                val start = TimeSource.Monotonic.markNow()
                log("BookieHttp --> $request")
                val maskedRequest =
                    if (logAuthBody) (subject as? OutgoingContent.ByteArrayContent)?.maskedBody() else null
                maskedRequest?.let { logBody("--> $request", it.body, log) }
                val result =
                    try {
                        proceed()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        log("BookieHttp <-- $request ${error::class.simpleName} (${start.elapsedNow().inWholeMilliseconds}ms)")
                        throw error
                    }
                if (result is HttpClientCall) {
                    log("BookieHttp <-- ${result.response.status.value} $request (${start.elapsedNow().inWholeMilliseconds}ms)")
                    if (logAuthBody) {
                        result.response
                            .maskedBody(maskedRequest)
                            ?.let { logBody("<-- $request", it, log) }
                    }
                }
            }
        }
    }

private fun OutgoingContent.ByteArrayContent.maskedBody(): MaskedAuthRequest? {
    if (!contentType?.contentSubtype.isJsonLogContent()) return null
    val bytes = bytes()
    return if (bytes.size <= AUTH_LOG_MAX_BODY_BYTES) maskAuthRequest(bytes.decodeToString()) else null
}

private suspend fun HttpResponse.maskedBody(request: MaskedAuthRequest?): String? {
    val subtype = contentType()?.contentSubtype
    // Ktor가 이미 저장한 응답만 읽어 호출자가 원래의 본문을 그대로 읽을 수 있게 한다.
    if (!isSaved || !subtype.isJsonLogContent()) return null
    val bytes =
        try {
            bodyAsChannel().readRemaining(AUTH_LOG_MAX_BODY_BYTES + 1).readByteArray()
        } catch (_: IOException) {
            return null
        }
    if (bytes.size > AUTH_LOG_MAX_BODY_BYTES) return null
    return maskAuthResponse(
        bytes.decodeToString(),
        status.value in 400..599 && subtype == "problem+json",
        request,
    )
}

private fun logBody(
    label: String,
    body: String,
    log: (String) -> Unit,
) {
    log("BookieHttp $label body")
    body.lineSequence().forEach { log("BookieHttp $it") }
}
