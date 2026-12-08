package com.bookie.app.presentation.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bookie.app.presentation.common.SystemBarsAppearance
import com.bookie.app.presentation.reader.ui.ReaderScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** 리더 진입점. ViewModel 을 받아 로딩·오류·본문 중 하나를 그린다. */
@Composable
internal fun ReaderRoute(
    bookId: String,
    onBack: () -> Unit,
) {
    val vm = koinViewModel<ReaderViewModel>(key = bookId) { parametersOf(bookId) }
    val state by vm.state.collectAsState()
    val settings by vm.settings.collectAsState()
    val palette = ReaderPalette.of(settings.dark)

    SystemBarsAppearance(dark = settings.dark)

    when (val s = state) {
        ReaderViewModel.UiState.Loading ->
            Box(
                Modifier.fillMaxSize().background(palette.background),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = palette.text) }

        is ReaderViewModel.UiState.Error ->
            Box(
                Modifier.fillMaxSize().background(palette.background).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("책을 열 수 없어요\n${s.message}", color = palette.text, textAlign = TextAlign.Center)
                    TextButton(onClick = vm::load) { Text("다시 시도", color = palette.selectionTint) }
                }
            }

        is ReaderViewModel.UiState.Ready -> ReaderScreen(vm = vm, book = s.book, onBack = onBack)
    }
}
