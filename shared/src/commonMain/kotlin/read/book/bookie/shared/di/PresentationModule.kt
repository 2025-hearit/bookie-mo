package read.book.bookie.shared.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import read.book.bookie.shared.presentation.conversation.ConversationViewModel
import read.book.bookie.shared.presentation.reader.ReaderViewModel

internal val presentationModule =
    module {
        viewModel { ConversationViewModel(get()) }
        viewModel { [bookId: String] -> ReaderViewModel(bookId, get(), get()) }
    }
