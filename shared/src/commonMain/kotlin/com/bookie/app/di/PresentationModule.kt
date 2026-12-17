package com.bookie.app.di

import com.bookie.app.presentation.reader.ReaderViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val presentationModule =
    module {
        viewModel { (bookId: String) -> ReaderViewModel(bookId, get(), get()) }
    }
