package read.book.bookie.shared.di

import org.koin.core.module.dsl.viewModel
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
        viewModel { [bookId: String] -> ReaderViewModel(bookId, get(), get()) }
    }
