package read.book.bookie.shared.di

import read.book.bookie.shared.presentation.reader.ReaderViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val presentationModule =
    module {
        viewModel { (bookId: String) -> ReaderViewModel(bookId, get(), get()) }
    }
