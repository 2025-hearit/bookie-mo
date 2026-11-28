package com.bookie.app.domain.conversation

internal interface ConversationRepository {
    suspend fun fetchConversations(): List<Conversation>
}
