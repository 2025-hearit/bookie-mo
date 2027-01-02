package read.book.bookie.shared.data.network

import io.ktor.client.call.HttpClientCall
import io.ktor.client.plugins.isSaved
import io.ktor.client.plugins.observer.ResponseObserver
import io.ktor.client.request.HttpSendPipeline
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.utils.io.readBuffer
import io.ktor.utils.io.readLine
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.io.readByteArray
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.TimeSource

private val prettyLogJson = Json { prettyPrint = true }
private val urlQueryPattern = Regex("""(https?://[^\s<>"?#\\]+)\?[^\s<>"#\\]+""", RegexOption.IGNORE_CASE)

internal fun parseLogJson(body: String): JsonElement? =
    try {
        prettyLogJson.parseToJsonElement(body)
    } catch (_: SerializationException) {
        null
    }

internal fun JsonElement.formatForLog(): String = prettyLogJson.encodeToString(JsonElement.serializer(), maskUrlQueries())

private fun JsonElement.maskUrlQueries(): JsonElement =
    when (this) {
        is JsonObject -> JsonObject(mapValues { (_, value) -> value.maskUrlQueries() })
        is JsonArray -> JsonArray(map { it.maskUrlQueries() })
        is JsonPrimitive -> if (isString) JsonPrimitive(content.maskUrlQueriesForLog()) else this
    }

private fun String.maskUrlQueriesForLog(): String = urlQueryPattern.replace(this) { "${it.groupValues[1]}?***" }

internal fun HttpClientFactory.withApiRequestLogging(log: (String) -> Unit): HttpClientFactory =
    { config, configure ->
        val apiUrl = Url(config.baseUrl)
        this(config) {
            configure(this)
            install(ResponseObserver) {
                filter { call ->
                    val url = call.request.url
                    !call.response.isSaved && url.isBookieApi(apiUrl) &&
                        !url.encodedPath.isAuthLogPath() && call.response.contentType().isTextLogContent()
                }
                onResponse { response ->
                    val request = response.call.request
                    log("BookieHttp <-- ${request.method.value} ${request.url.encodedPath} body")
                    // Ktor가 분기한 복사본을 읽으므로 SSE 응답은 도착하는 대로 원래 호출자에게도 전달된다.
                    val channel = response.bodyAsChannel()
                    val isEventStream = response.contentType()?.withoutParameters() == ContentType.Text.EventStream
                    while (true) {
                        val line = channel.readLine() ?: break
                        val eventData =
                            if (isEventStream && line.startsWith("data:")) {
                                parseLogJson(line.substringAfter(':'))?.formatForLog()
                            } else {
                                null
                            }
                        val loggedLine = if (eventData == null) line.maskUrlQueriesForLog() else "data: $eventData"
                        loggedLine.lineSequence().forEach { logBodyLine(it, log) }
                    }
                }
            }
        }.also { client ->
            // 실제 전송마다 기록하므로 401 이후 재시도도 별도 응답으로 보인다.
            client.sendPipeline.intercept(HttpSendPipeline.Monitoring) {
                val url = context.url.build()
                if (!url.isBookieApi(apiUrl)) return@intercept

                val request = "${context.method.value} ${url.encodedPath}"
                val authPath = url.encodedPath.isAuthLogPath()
                val start = TimeSource.Monotonic.markNow()
                log("BookieHttp --> $request")
                val requestBody = (subject as? OutgoingContent.ByteArrayContent)?.textBody(authPath)
                val maskedRequest = if (authPath) requestBody?.let(::maskAuthRequest) else null
                val loggedRequest = if (authPath) maskedRequest?.body else requestBody
                loggedRequest?.let { logBody("--> $request", it, log) }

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
                    val response = result.response
                    log("BookieHttp <-- ${response.status.value} $request (${start.elapsedNow().inWholeMilliseconds}ms)")
                    val responseUrl = result.request.url
                    if (response.isSaved && responseUrl.isBookieApi(apiUrl) && responseUrl.encodedPath == url.encodedPath) {
                        response.textBody(authPath, maskedRequest)?.let { logBody("<-- $request", it, log) }
                    }
                }
            }
        }
    }

private fun Url.isBookieApi(apiUrl: Url): Boolean =
    protocol == apiUrl.protocol && host == apiUrl.host && port == apiUrl.port && encodedPath.startsWith("/v1/")

private fun ContentType?.isTextLogContent(): Boolean =
    this != null &&
        (
            contentType == "text" || contentSubtype.isJsonLogContent() || contentSubtype == "xml" ||
                contentSubtype.endsWith("+xml") || contentSubtype == "x-www-form-urlencoded"
        )

private fun OutgoingContent.ByteArrayContent.textBody(authPath: Boolean): String? {
    if (authPath && !contentType?.contentSubtype.isJsonLogContent()) return null
    if (!contentType.isTextLogContent()) return null
    val bytes = bytes()
    return if (bytes.isEmpty() || (authPath && bytes.size > AUTH_LOG_MAX_BODY_BYTES)) null else bytes.decodeToString()
}

private suspend fun HttpResponse.textBody(
    authPath: Boolean,
    request: MaskedAuthRequest?,
): String? {
    val type = contentType()
    val subtype = type?.contentSubtype
    if (!type.isTextLogContent() || (authPath && !subtype.isJsonLogContent())) return null
    val bytes =
        try {
            val channel = bodyAsChannel()
            (if (authPath) channel.readBuffer(AUTH_LOG_MAX_BODY_BYTES + 1) else channel.readBuffer()).readByteArray()
        } catch (_: IOException) {
            return null
        }
    if (bytes.isEmpty() || (authPath && bytes.size > AUTH_LOG_MAX_BODY_BYTES)) return null

    val body = bytes.decodeToString()
    return when {
        authPath -> maskAuthResponse(body, status.value in 400..599 && subtype == "problem+json", request)
        subtype.isJsonLogContent() -> parseLogJson(body)?.formatForLog() ?: body.maskUrlQueriesForLog()
        else -> body.maskUrlQueriesForLog()
    }
}

private fun logBody(
    label: String,
    body: String,
    log: (String) -> Unit,
) {
    log("BookieHttp $label body")
    body.lineSequence().forEach { logBodyLine(it, log) }
}

private fun logBodyLine(
    line: String,
    log: (String) -> Unit,
) {
    // Logcat의 줄 길이 제한 안에서 긴 JSON 한 줄도 여러 번에 나눠 출력한다.
    var start = 0
    do {
        var end = (start + 900).coerceAtMost(line.length)
        if (end < line.length && line[end - 1].isHighSurrogate()) end--
        log("BookieHttp ${line.substring(start, end)}")
        start = end
    } while (start < line.length)
}
