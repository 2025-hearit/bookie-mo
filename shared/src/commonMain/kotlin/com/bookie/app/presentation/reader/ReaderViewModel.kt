package com.bookie.app.presentation.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookie.app.domain.reader.ReaderPreferences
import com.bookie.app.domain.reader.ReaderSettings
import com.bookie.app.domain.reader.SavedPosition
import com.bookie.app.domain.book.BookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.IOException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** 리더 화면 상태: 책 로딩, 보기 설정, 읽은 위치, 좋아요·메모, 문단 팝업. */
internal class ReaderViewModel(
    private val bookId: String,
    private val repository: BookRepository,
    private val preferences: ReaderPreferences,
) : ViewModel() {
    sealed interface UiState {
        data object Loading : UiState

        data class Error(val message: String) : UiState

        data class Ready(val book: ReaderBook) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _settings = MutableStateFlow(preferences.loadSettings())
    val settings: StateFlow<ReaderSettings> = _settings.asStateFlow()

    private val _annotations = MutableStateFlow<List<Annotation>>(emptyList())
    val annotations: StateFlow<List<Annotation>> = _annotations.asStateFlow()

    private val _popup = MutableStateFlow<PopupState?>(null)
    val popup: StateFlow<PopupState?> = _popup.asStateFlow()

    /** 마지막 읽은 위치 (앱 재실행 / 설정 변경으로 페이지가 다시 나뉘어도 복원). */
    var position: ReadingPosition = ReadingPosition()
        private set

    private data class VisibleRange(val first: String, val last: String)

    private var visible: VisibleRange? = null
    private var uploaded: VisibleRange? = null
    private val uploadLock = Mutex()
    private var uploadJob: Job? = null
    private var characterJob: Job? = null

    init {
        load()
    }

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value =
                try {
                    val book = repository.openBook(bookId).toReaderBook()
                    position = restorePosition(book)
                    UiState.Ready(book)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: IOException) {
                    UiState.Error("인터넷 연결을 확인해 주세요")
                } catch (_: Exception) {
                    // 예외 메시지에 서명 URL 이 들어갈 수 있어 화면에 그대로 보이지 않는다.
                    UiState.Error("잠시 뒤 다시 시도해 주세요")
                }
        }
    }

    /** 이 기기에 저장한 위치가 먼저고, 없으면 서버의 위치. */
    private suspend fun restorePosition(book: ReaderBook): ReadingPosition {
        preferences.loadPosition(bookId)?.let { return book.positionOf(it.paragraphId, it.offset) }
        return ignoringFailure { repository.currentParagraph(bookId) }?.let { book.positionOf(it) } ?: ReadingPosition()
    }

    fun savePosition(p: ReadingPosition) {
        if (p == position) return
        position = p
        val book = (_state.value as? UiState.Ready)?.book ?: return
        val paragraphId = book.paragraphIdAt(p) ?: return
        // 장 제목·구분선 위치면 뒤따르는 문단의 처음으로 저장한다.
        val onParagraph = book.chapters[p.chapter].blocks[p.block].paragraphId != null
        preferences.savePosition(bookId, SavedPosition(paragraphId, if (onParagraph) p.offset else 0))
    }

    /** 화면에 보이는 첫 문단과 마지막 문단. 잠시 머물면 서버에 올린다. */
    fun onVisibleParagraphs(
        first: String,
        last: String,
    ) {
        val range = VisibleRange(first, last)
        if (range == visible) return
        visible = range
        uploadJob?.cancel()
        uploadJob =
            viewModelScope.launch {
                delay(UPLOAD_DELAY_MS)
                uploadProgress()
            }
    }

    /** 실패하면 [uploaded] 가 그대로라서 다음에 다시 올린다. */
    private suspend fun uploadProgress() =
        uploadLock.withLock {
            val range = visible ?: return@withLock
            if (range == uploaded) return@withLock
            ignoringFailure {
                repository.saveProgress(bookId, current = range.first, furthest = range.last)
                uploaded = range
            }
        }

    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        val before = _settings.value
        _settings.update(transform)
        // 글자 배치가 바뀌면 팝업이 가리키던 문단의 위치도 바뀐다.
        if (_settings.value.copy(dark = before.dark) != before) showPopup(null)
        preferences.saveSettings(_settings.value)
    }

    fun showPopup(popup: PopupState?) {
        _popup.value = popup
        characterJob?.cancel()
        if (popup == null) return
        characterJob =
            viewModelScope.launch {
                // 서버는 읽은 곳까지의 인물만 알려 주므로 위치를 먼저 올린다.
                uploadProgress()
                val characters =
                    ignoringFailure { repository.characters(bookId, popup.sentenceId) }
                val inScene = characters?.filter { it.inScene }.orEmpty()
                _popup.update { current ->
                    if (current?.paragraphId == popup.paragraphId) {
                        current.copy(
                            characters =
                                if (characters == null) PopupCharacters.Failed else PopupCharacters.Loaded(inScene),
                        )
                    } else {
                        current
                    }
                }
            }
    }

    fun annotationFor(paragraphId: String): Annotation? = _annotations.value.firstOrNull { it.paragraphId == paragraphId }

    fun toggleLike(
        paragraphId: String,
        text: String,
    ) = _annotations.update { list ->
        val existing = list.firstOrNull { it.paragraphId == paragraphId }
        if (existing == null) {
            list + Annotation(newId(), paragraphId, text, liked = true)
        } else {
            list.map { if (it.id == existing.id) it.copy(liked = !it.liked) else it }.filterNot { it.isEmpty }
        }
    }

    fun saveMemo(
        paragraphId: String,
        text: String,
        memo: String,
    ) = _annotations.update { list ->
        val value = memo.trim().ifBlank { null }
        val existing = list.firstOrNull { it.paragraphId == paragraphId }
        if (existing == null) {
            if (value == null) list else list + Annotation(newId(), paragraphId, text, memo = value)
        } else {
            list.map { if (it.id == existing.id) it.copy(memo = value) else it }.filterNot { it.isEmpty }
        }
    }

    fun deleteAnnotation(id: String) = _annotations.update { list -> list.filterNot { it.id == id } }

    @OptIn(ExperimentalUuidApi::class)
    private fun newId(): String = Uuid.random().toString()

    /** 읽기를 막지 않아야 하는 통신에 쓴다. 실패하면 null */
    private suspend fun <T> ignoringFailure(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val UPLOAD_DELAY_MS = 1_000L
    }
}
