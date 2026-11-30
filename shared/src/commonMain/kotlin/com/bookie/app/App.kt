package com.bookie.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookie.app.presentation.reader.ReaderPalette
import com.bookie.app.presentation.reader.ReaderViewModel
import com.bookie.app.presentation.reader.ui.ReaderScreen
import com.bookie.app.presentation.common.SystemBarsAppearance
import com.bookie.app.di.AppContainer

/** 서재 화면이 생기기 전까지 바로 여는 책 */
private const val BOOK_ID = "demian"

/** Android(MainActivity)와 iOS(MainViewController)가 같이 띄우는 첫 화면. 지금은 바로 리더를 연다. */
@Composable
fun App() {
    MaterialTheme {
        val vm = viewModel { ReaderViewModel(BOOK_ID, AppContainer.bookRepository, AppContainer.readerPreferences) }
        val state by vm.state.collectAsState()
        val settings by vm.settings.collectAsState()
        val palette = ReaderPalette.of(settings.dark)

        SystemBarsAppearance(dark = settings.dark)

        when (val s = state) {
            ReaderViewModel.UiState.Loading -> Box(
                Modifier.fillMaxSize().background(palette.background),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = palette.text) }

            is ReaderViewModel.UiState.Error -> Box(
                Modifier.fillMaxSize().background(palette.background).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("책을 열 수 없어요\n${s.message}", color = palette.text, textAlign = TextAlign.Center)
                    TextButton(onClick = vm::load) { Text("다시 시도", color = palette.selectionTint) }
                }
            }

            is ReaderViewModel.UiState.Ready -> ReaderScreen(vm = vm, book = s.book)
        }
    }
}
