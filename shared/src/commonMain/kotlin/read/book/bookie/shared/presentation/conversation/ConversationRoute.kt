package read.book.bookie.shared.presentation.conversation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_create_error
import bookie.shared.generated.resources.conversation_delete_error
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState

@Composable
internal fun ConversationRoute(
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onSentences: () -> Unit,
) {
    // 상세 화면을 닫은 뒤에도 대화별 전송을 계속 처리한다.
    val storeOwner = rememberViewModelStoreOwner(parent = LocalViewModelStoreOwner.current)
    val viewModel = koinViewModel<ConversationViewModel>(viewModelStoreOwner = storeOwner)
    val uiState by viewModel.state.collectAsState()
    var selectedConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    val closeConversation: () -> Unit = { selectedConversationId = null }
    val listStateHolder = rememberSaveableStateHolder()
    val snackbarHostState = remember { SnackbarHostState() }
    val list = uiState as? ConversationUiState.Success
    val conversation = list?.conversations?.firstOrNull { it.id == selectedConversationId }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ConversationEffect.OpenConversation -> {
                    selectedConversationId = effect.id
                }

                ConversationEffect.CreateFailed -> {
                    launch {
                        snackbarHostState.showSnackbar(
                            getString(Res.string.conversation_create_error),
                        )
                    }
                }

                ConversationEffect.DeleteFailed -> {
                    launch {
                        snackbarHostState.showSnackbar(
                            getString(Res.string.conversation_delete_error),
                        )
                    }
                }
            }
        }
    }

    systemBackHandler(true, if (conversation == null) onHome else closeConversation)
    if (conversation != null) {
        key(conversation.id) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides storeOwner) {
                ConversationDetailRoute(
                    conversation = conversation,
                    characterArtwork =
                        list.candidates.firstOrNull {
                            it.bookId == conversation.bookId && it.characterId == conversation.characterId
                        },
                    onBack = closeConversation,
                    onConversationChanged = viewModel::refreshConversations,
                )
            }
        }
    } else {
        listStateHolder.SaveableStateProvider("conversations") {
            ConversationScreen(
                uiState = uiState,
                onHome = onHome,
                onLibrary = onLibrary,
                onSentences = onSentences,
                onIntent = viewModel::onIntent,
                snackbarHostState = snackbarHostState,
            )
        }
    }
}
