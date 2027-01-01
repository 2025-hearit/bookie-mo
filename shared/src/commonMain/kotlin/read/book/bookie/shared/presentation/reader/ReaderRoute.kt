package read.book.bookie.shared.presentation.reader

import androidx.compose.foundation.background
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_error_network
import bookie.shared.generated.resources.reader_error_title
import bookie.shared.generated.resources.reader_error_unknown
import bookie.shared.generated.resources.reader_retry
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import read.book.bookie.shared.presentation.common.KeepScreenOn
import read.book.bookie.shared.presentation.common.SystemBarsAppearance
import read.book.bookie.shared.presentation.reader.ui.ReaderScreen
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.parameter.parametersOf
import read.book.bookie.shared.data.auth.AuthStatus

/** 리더 진입점. ViewModel 의 상태를 받아 로딩·오류·본문 중 하나를 그리고, 입력은 Intent 로 보낸다. */
@Composable
internal fun ReaderRoute(
    bookId: String,
    onBack: () -> Unit,
    session: AuthStatus.SignedIn? = null,
) {
    val vm =
        koinViewModel<ReaderViewModel>(key = bookId) {
            parametersOf(bookId, session?.accountId, session?.readerWorkScope())
        }
    val state by vm.state.collectAsState()
    val onIntent = remember(vm) { vm::onIntent }
    // 위치는 페이지를 넘길 때마다 바뀌므로 화면이 다시 그려지지 않게 필요할 때 꺼내 읽는다.
    val currentPosition = remember(vm) { { vm.state.value.position } }
    // 진행률도 페이지마다 바뀐다. 하단 바만 다시 그리도록 값이 바뀔 때만 흘려보내고 꺼내 읽게 한다.
    val progress = remember(vm) { vm.state.map { it.progress }.distinctUntilChanged() }.collectAsState(null)
    val palette = ReaderPalette.of(state.settings.dark)

    DisposableEffect(vm) { onDispose { vm.onIntent(ReaderIntent.Leave) } }

    SystemBarsAppearance(dark = state.settings.dark)

    when (val content = state.content) {
        ReaderContent.Loading ->
            Box(
                Modifier.fillMaxSize().background(palette.background),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = palette.text) }

        is ReaderContent.Error ->
            Box(
                Modifier.fillMaxSize().background(palette.background).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val reason =
                        when (content.reason) {
                            LoadError.Network -> Res.string.reader_error_network
                            LoadError.Unknown -> Res.string.reader_error_unknown
                        }
                    Text(
                        stringResource(Res.string.reader_error_title) + "\n" + stringResource(reason),
                        color = palette.text,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = { onIntent(ReaderIntent.Load) }) { Text(stringResource(Res.string.reader_retry), color = palette.selectionTint) }
                }
            }

        is ReaderContent.Ready -> {
            KeepScreenOn()
            ReaderScreen(
                book = content.book,
                settings = state.settings,
                annotations = state.annotations,
                popup = state.popup,
                bookmarks = state.bookmarks,
                returnPoint = state.returnPoint,
                share = state.share,
                currentPosition = currentPosition,
                progress = { progress.value },
                effects = vm.effects,
                onIntent = onIntent,
                onBack = onBack,
            )
        }
    }
}
