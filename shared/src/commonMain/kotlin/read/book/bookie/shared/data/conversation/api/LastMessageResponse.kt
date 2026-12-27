package read.book.bookie.shared.data.conversation.api

import kotlinx.serialization.Serializable

@Serializable
internal data class LastMessageResponse(
    val role: String,
    val text: String,
)
