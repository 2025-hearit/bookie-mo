package read.book.bookie.shared.di

import read.book.bookie.shared.presentation.reader.ReaderViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** 화면이 닫혀도 끝까지 해야 하는 일(나갈 때 읽던 위치 올리기 등)에 쓰는 앱 전체 스코프 */
internal val AppScope = named("appScope")

internal val presentationModule =
    module {
        single(AppScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        viewModel { (bookId: String) -> ReaderViewModel(bookId, get(), get(), get(), get(AppScope)) }
    }
