package read.book.bookie.shared.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import read.book.bookie.shared.presentation.conversation.ConversationDetailViewModel
import read.book.bookie.shared.presentation.conversation.ConversationViewModel
import read.book.bookie.shared.presentation.reader.ReaderViewModel

/** 화면이 닫혀도 끝까지 해야 하는 일(나갈 때 읽던 위치 올리기 등)에 쓰는 앱 전체 스코프 */
internal val AppScope = named("appScope")

internal val presentationModule =
    module {
        single(AppScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        viewModel { ConversationViewModel(get()) }
        viewModel { [conversationId: String, onConversationChanged: () -> Unit] ->
            ConversationDetailViewModel(conversationId, get(), onConversationChanged)
        }
        viewModel { parameters ->
            val bookId: String = parameters[0]
            val accountId = parameters.values.getOrNull(1) as? String
            val readerScope = parameters.values.getOrNull(2) as? CoroutineScope
            ReaderViewModel(
                bookId,
                get { parametersOf(accountId) },
                get { parametersOf(accountId) },
                get(),
                readerScope ?: get(AppScope),
            )
        }
    }
