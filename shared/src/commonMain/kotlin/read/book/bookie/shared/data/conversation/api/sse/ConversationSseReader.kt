package read.book.bookie.shared.data.conversation.api.sse

import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.charsets.TooLongLineException
import io.ktor.utils.io.readLineStrictTo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import read.book.bookie.shared.data.conversation.api.dto.ConversationMessageResponse
import read.book.bookie.shared.data.network.BookieJson

private const val MAX_SSE_LINE_BYTES = 64L * 1024
private const val MAX_SSE_EVENT_BYTES = 256L * 1024

internal suspend fun ByteReadChannel.readConversationEvent(): ConversationSseEvent? {
    var name = "message"
    var eventBytes = 0L
    val data = mutableListOf<String>()
    while (true) {
        val buffer = StringBuilder()
        val lineBytes =
            try {
                readLineStrictTo(buffer, limit = MAX_SSE_LINE_BYTES)
            } catch (e: TooLongLineException) {
                throw SerializationException("SSE line exceeds $MAX_SSE_LINE_BYTES bytes", e)
            }
        if (lineBytes < 0) return null
        val line = buffer.toString().removePrefix("\uFEFF")
        if (line.isEmpty()) {
            if (data.isNotEmpty()) {
                val event = decodeEvent(name, data.joinToString("\n"))
                if (event != null) return event
                data.clear()
            }
            name = "message"
            eventBytes = 0
            continue
        }

        eventBytes += lineBytes + 1
        if (eventBytes > MAX_SSE_EVENT_BYTES) {
            throw SerializationException("SSE event exceeds $MAX_SSE_EVENT_BYTES bytes")
        }

        val value = line.substringAfter(':', "").removePrefix(" ")
        when (line.substringBefore(':')) {
            "event" -> name = value.ifEmpty { "message" }
            "data" -> data.add(value)
        }
    }
}

private fun decodeEvent(
    name: String,
    data: String,
): ConversationSseEvent? =
    when (name) {
        "phase" -> {
            when (BookieJson.decodeFromString<PhaseResponse>(data).phase) {
                "thinking" -> ConversationSseEvent.Thinking
                "checking" -> ConversationSseEvent.Checking
                else -> null
            }
        }

        "message" -> {
            ConversationSseEvent.Message(BookieJson.decodeFromString<ConversationMessageResponse>(data))
        }

        "quota" -> {
            ConversationSseEvent.Quota(BookieJson.decodeFromString<QuotaResponse>(data).turnsLeft)
        }

        "error" -> {
            ConversationSseEvent.Error(BookieJson.decodeFromString<ErrorResponse>(data).status)
        }

        "done" -> {
            ConversationSseEvent.Done
        }

        else -> {
            null
        }
    }

@Serializable
private data class PhaseResponse(
    val phase: String,
)

@Serializable
private data class QuotaResponse(
    @SerialName("turns_left") val turnsLeft: Int,
)

@Serializable
private data class ErrorResponse(
    val status: Int,
)
