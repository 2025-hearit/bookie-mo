package com.bookie.app.presentation.store

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookie.app.domain.billing.BookStore
import com.bookie.app.domain.billing.BookStoreState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 로그인한 사용자의 책 구매. 앱에 하나 두고(BookieApp), 화면 회전에도 살아 있다.
 * 계정이 바뀌면 [onSignedIn] 이 그 계정 기준으로 다시 맞춘다 (가진 책은 서버의 `owned` 가 기준).
 *
 * 리더·챗은 [LocalBookStore] 로 이것을 받아 잠긴 장·402 에서 [LockedBookPurchase] 를 띄운다.
 *
 * @param createStore 이 ViewModel 의 scope 로 저장소를 만든다 (스토어 알림을 그동안 받는다)
 */
internal class BookStoreViewModel(
    createStore: (CoroutineScope) -> BookStore,
) : ViewModel() {
    private val store: BookStore = createStore(viewModelScope)

    val state: StateFlow<BookStoreState> = store.state

    private val mutableMessage = MutableStateFlow<StoreMessage?>(null)
    val message: StateFlow<StoreMessage?> = mutableMessage.asStateFlow()

    /** 앱을 연 뒤 복원을 마친 계정. 화면 회전으로 다시 부르지 않게 한다 */
    private var restoredFor: String? = null

    init {
        viewModelScope.launch {
            store.events.collect { event -> event.toMessage()?.let { mutableMessage.value = it } }
        }
    }

    /**
     * 앱을 열 때·로그인 뒤 계정마다 한 번. 처리하지 못한 구매(서버에 보내기 전에 앱이 꺼짐, 대기 → 결제됨)를 서버에 다시 보낸다.
     * 3일 안에 서버가 acknowledge 하지 않으면 Google 이 자동 환불하므로 빠뜨리지 않는다.
     *
     * @param accountId 로그인한 계정 id. 예전 버전에서 저장해 모르면 null
     */
    fun onSignedIn(accountId: String?) {
        val key = accountId ?: UNKNOWN_ACCOUNT
        if (restoredFor == key) return
        restoredFor = key
        mutableMessage.value = null
        viewModelScope.launch { store.restore(quiet = true) }
    }

    fun refresh() {
        viewModelScope.launch { store.refresh() }
    }

    fun buy(book: String) {
        viewModelScope.launch { store.buy(book) }
    }

    fun restore() {
        viewModelScope.launch { store.restore(quiet = false) }
    }

    fun consumeMessage() {
        mutableMessage.value = null
    }

    private companion object {
        const val UNKNOWN_ACCOUNT = "-"
    }
}

/** 로그인한 뒤에만 들어 있다. 결제를 붙이지 않은 플랫폼(iOS 지금)에서는 null */
internal val LocalBookStore = staticCompositionLocalOf<BookStoreViewModel?> { null }
