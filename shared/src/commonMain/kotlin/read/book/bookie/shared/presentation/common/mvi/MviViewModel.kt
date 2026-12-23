package read.book.bookie.shared.presentation.common.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * 화면 하나의 MVI 틀.
 *
 * - 상태 [S] 는 [state] 하나로만 내보내고, [setState] 로만 바꾼다.
 * - 화면은 입력을 모두 [onIntent] 로 보낸다.
 * - 스낵바·화면 이동처럼 한 번만 처리할 일은 [E] 로 [effects] 에 보낸다.
 */
abstract class MviViewModel<S, I, E>(initialState: S) : ViewModel() {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.BUFFERED)
    val effects: Flow<E> = _effects.receiveAsFlow()

    protected val currentState: S get() = _state.value

    abstract fun onIntent(intent: I)

    protected fun setState(reduce: S.() -> S) = _state.update(reduce)

    protected fun sendEffect(effect: E) {
        _effects.trySend(effect)
    }
}
