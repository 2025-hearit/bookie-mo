package read.book.bookie.shared.presentation.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import read.book.bookie.shared.domain.conversation.Conversation

@Composable
internal fun ConversationDetailRoute(
    conversation: Conversation,
    onBack: () -> Unit,
    onMessageSent: () -> Unit,
) {
    val viewModel =
        koinViewModel<ConversationDetailViewModel>(key = "conversation-detail:${conversation.id}") {
            parametersOf(conversation.id, onMessageSent)
        }
    val uiState by viewModel.state.collectAsState()

    ConversationDetailScreen(
        conversation = conversation,
        uiState = uiState,
        onBack = onBack,
        onIntent = viewModel::onIntent,
    )
}
