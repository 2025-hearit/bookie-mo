package read.book.bookie.shared.presentation.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState

@Composable
internal fun ConversationDetailRoute(
    conversation: Conversation,
    onBack: () -> Unit,
    onConversationChanged: () -> Unit,
) {
    val viewModel =
        koinViewModel<ConversationDetailViewModel>(key = "conversation-detail:${conversation.id}") {
            parametersOf(conversation.id, onConversationChanged)
        }
    val uiState by viewModel.state.collectAsState()
    val canMarkRead = uiState is ConversationDetailUiState.Success && conversation.unreadCount > 0

    LaunchedEffect(viewModel, canMarkRead) {
        if (canMarkRead) viewModel.markRead()
    }

    ConversationDetailScreen(
        conversation = conversation,
        uiState = uiState,
        onBack = onBack,
        onIntent = viewModel::onIntent,
    )
}
