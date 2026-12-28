package read.book.bookie.shared.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import read.book.bookie.shared.presentation.conversation.ConversationDetailViewModel
import read.book.bookie.shared.presentation.conversation.ConversationViewModel
import read.book.bookie.shared.presentation.reader.ReaderViewModel

internal val presentationModule =
    module {
        viewModel { ConversationViewModel(get()) }
        viewModel { [conversationId: String, onMessageSent: () -> Unit] ->
            ConversationDetailViewModel(conversationId, get(), onMessageSent)
        }
        viewModel { parameters ->
            val bookId: String = parameters[0]
            val accountId = parameters.values.getOrNull(1) as? String
            ReaderViewModel(
                bookId,
                get { parametersOf(accountId) },
                get { parametersOf(accountId) },
            )
        }
    }
