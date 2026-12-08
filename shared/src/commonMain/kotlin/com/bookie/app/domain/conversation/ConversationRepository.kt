package com.bookie.app.domain.conversation

import kotlinx.collections.immutable.ImmutableList

internal interface ConversationRepository {
    suspend fun fetchConversations(): ImmutableList<Conversation>
}
