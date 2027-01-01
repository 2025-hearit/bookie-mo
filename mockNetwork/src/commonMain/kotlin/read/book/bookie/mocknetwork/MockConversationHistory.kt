package read.book.bookie.mocknetwork

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlin.time.Clock

private val clientMessageIdPattern = Regex("[A-Za-z0-9_-]{8,64}")

internal data class MockSend(
    val clientMessageId: String,
    val text: String,
)

internal data class MockConversationEvent(
    val name: String,
    val data: JsonObject,
)

internal fun parseMockSend(body: String): MockSend? {
    val fields =
        runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
    val clientMessageId =
        (fields["client_message_id"] as? JsonPrimitive)?.contentOrNull ?: return null
    val text = (fields["text"] as? JsonPrimitive)?.contentOrNull ?: return null
    if (!clientMessageId.matches(clientMessageIdPattern) || text.isBlank() || text.length > 400) return null
    return MockSend(clientMessageId, text)
}

internal class MockConversationHistory(
    private val bookId: String,
    initialMessages: JsonArray,
    private var unreadCount: Int,
) {
    private val mutex = Mutex()
    private val messages = initialMessages.map { it.jsonObject }.toMutableList()
    private val replies = mutableMapOf<String, JsonObject>()
    private val failedIds = mutableSetOf<String>()
    private var turnsUsed = messages.count { it["role"] == JsonPrimitive("user") }

    suspend fun summary(conversation: JsonObject): JsonObject = mutex.withLock { buildSummary(conversation) }

    suspend fun markRead(conversation: JsonObject): JsonObject =
        mutex.withLock {
            unreadCount = 0
            buildSummary(conversation)
        }

    private fun buildSummary(conversation: JsonObject): JsonObject =
        buildJsonObject {
            conversation.forEach { (key, value) -> put(key, value) }
            put("unread_count", unreadCount)
            messages.firstOrNull()?.let { lastMessage ->
                put(
                    "last_message",
                    buildJsonObject {
                        put("role", lastMessage.getValue("role"))
                        put("text", lastMessage.getValue("text"))
                        put("at", lastMessage.getValue("created_at"))
                    },
                )
                put("updated_at", lastMessage.getValue("created_at"))
            }
        }

    suspend fun page(
        before: String?,
        limit: Int,
    ): JsonObject =
        mutex.withLock {
            val older =
                if (before == null) {
                    messages
                } else {
                    messages
                        .dropWhile {
                            it["id"] != JsonPrimitive(before)
                        }.drop(1)
                }
            buildJsonObject {
                put("messages", JsonArray(older.take(limit)))
                put("has_more", older.size > limit)
            }
        }

    suspend fun send(send: MockSend): List<MockConversationEvent> =
        mutex.withLock {
            replies[send.clientMessageId]?.let { return@withLock finish(it) }

            val phases =
                listOf(
                    event("phase") { put("phase", "thinking") },
                    event("phase") { put("phase", "checking") },
                )
            if (send.text == "재시도 테스트" && failedIds.add(send.clientMessageId)) {
                return@withLock phases +
                    event("error") {
                        put("status", 500)
                        put("detail", "Mock send failed on the first attempt")
                    }
            }

            val id = send.clientMessageId
            val createdAt = Clock.System.now().toString()
            turnsUsed++
            val user =
                buildJsonObject {
                    put("id", "mock-user-$id")
                    put("role", "user")
                    put("text", send.text)
                    put("client_message_id", id)
                    put("created_at", createdAt)
                }
            val reply =
                buildJsonObject {
                    put("id", "mock-reply-$id")
                    put("role", "character")
                    put("text", "그렇게 생각한 이유를 조금 더 들려줄래?")
                    put("reply_to", id)
                    put("created_at", createdAt)
                    put("suggestions", JsonArray(listOf(JsonPrimitive("내가 읽은 장면을 이야기해 볼게."))))
                    if (turnsUsed >= 3) {
                        put(
                            "card",
                            buildJsonObject {
                                put("scene_id", "mock-scene-$bookId")
                                put("text", "인물의 마음이 바뀌는 장면을 떠올려 보세요.")
                            },
                        )
                    }
                }
            messages.addAll(0, listOf(reply, user))
            unreadCount = 1
            replies[id] = reply
            phases + finish(reply)
        }

    private fun finish(reply: JsonObject): List<MockConversationEvent> =
        listOf(
            MockConversationEvent("message", reply),
            event("quota") {
                put("book", bookId)
                put("turns_left", (50 - turnsUsed).coerceAtLeast(0))
            },
            event("done") {},
        )

    private fun event(
        name: String,
        block: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit,
    ) = MockConversationEvent(name, buildJsonObject(block))
}
