package read.book.bookie.shared.presentation.conversation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.compose.serialization.serializers.SnapshotStateListSerializer
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import read.book.bookie.shared.presentation.conversation.contract.ConversationEffect
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState

@Serializable
private sealed interface ConversationDestination : NavKey {
    @Serializable
    data object List : ConversationDestination

    @Serializable
    data class Detail(
        val id: String,
    ) : ConversationDestination
}

@Composable
internal fun ConversationRoute(
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onSentences: () -> Unit,
) {
    // 상세 화면을 닫은 뒤에도 대화별 전송을 계속 처리한다.
    val storeOwner = rememberViewModelStoreOwner(parent = LocalViewModelStoreOwner.current)
    val viewModel = koinViewModel<ConversationViewModel>(viewModelStoreOwner = storeOwner)
    val uiState by viewModel.state.collectAsState()
    val backStack =
        rememberSerializable(serializer = SnapshotStateListSerializer<ConversationDestination>()) {
            mutableStateListOf<ConversationDestination>(ConversationDestination.List)
        }
    val closeConversation: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ConversationEffect.OpenConversation -> {
                    if (backStack.last() == ConversationDestination.List) {
                        backStack.add(ConversationDestination.Detail(effect.id))
                    }
                }
            }
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = closeConversation,
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        entryProvider = { destination ->
            NavEntry(destination) {
                val state = uiState
                val conversation =
                    if (destination is ConversationDestination.Detail && state is ConversationUiState.Success) {
                        state.conversations.firstOrNull { it.id == destination.id }
                    } else {
                        null
                    }
                if (conversation != null) {
                    CompositionLocalProvider(LocalViewModelStoreOwner provides storeOwner) {
                        ConversationDetailRoute(
                            conversation = conversation,
                            onBack = closeConversation,
                            onConversationChanged = viewModel::refreshConversations,
                        )
                    }
                } else {
                    if (destination is ConversationDestination.Detail && state is ConversationUiState.Success) {
                        LaunchedEffect(destination) { closeConversation() }
                    }
                    ConversationScreen(
                        uiState = state,
                        onHome = onHome,
                        onLibrary = onLibrary,
                        onSentences = onSentences,
                        onIntent = viewModel::onIntent,
                    )
                }
            }
        },
    )
}
