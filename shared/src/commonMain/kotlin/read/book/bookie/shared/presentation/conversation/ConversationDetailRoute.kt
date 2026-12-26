package read.book.bookie.shared.presentation.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import read.book.bookie.shared.domain.conversation.Conversation

@Composable
internal fun ConversationDetailRoute(
    conversation: Conversation,
    onBack: () -> Unit,
) {
    val storeOwner = rememberViewModelStoreOwner(parent = LocalViewModelStoreOwner.current)
    val viewModel =
        koinViewModel<ConversationDetailViewModel>(viewModelStoreOwner = storeOwner) {
            parametersOf(conversation.id)
        }
    val uiState by viewModel.state.collectAsState()

    ConversationDetailScreen(
        conversation = conversation,
        uiState = uiState,
        onBack = onBack,
        onIntent = viewModel::onIntent,
    )
}
