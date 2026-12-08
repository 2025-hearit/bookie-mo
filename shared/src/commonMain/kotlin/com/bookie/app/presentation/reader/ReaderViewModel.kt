package com.bookie.app.presentation.reader

import androidx.lifecycle.viewModelScope
import com.bookie.app.domain.book.BookRepository
import com.bookie.app.domain.common.DataError
import com.bookie.app.domain.reader.ReaderPreferences
import com.bookie.app.domain.reader.ReaderSettings
import com.bookie.app.domain.reader.SavedPosition
import com.bookie.app.presentation.common.mvi.MviViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** 리더 화면: 책 로딩, 보기 설정, 읽은 위치, 좋아요·메모, 문단 팝업. */
internal class ReaderViewModel(
    private val bookId: String,
    private val repository: BookRepository,
    private val preferences: ReaderPreferences,
) : MviViewModel<ReaderUiState, ReaderIntent, ReaderEffect>(
        ReaderUiState(settings = preferences.loadSettings()),
    ) {
    private data class VisibleRange(val first: String, val last: String)

    private var visible: VisibleRange? = null
    private var uploaded: VisibleRange? = null
    private val uploadLock = Mutex()
    private var uploadJob: Job? = null
    private var characterJob: Job? = null

    /** 마지막으로 고른 카드 스타일. 다음에 시트를 열 때 그대로 쓴다. */
    private var shareStyle = ShareCardStyle.Night

    init {
        onIntent(ReaderIntent.Load)
    }

    override fun onIntent(intent: ReaderIntent) {
        when (intent) {
            ReaderIntent.Load -> load()
            is ReaderIntent.MovePosition -> movePosition(intent.position)
            is ReaderIntent.ChangeVisibleParagraphs -> changeVisible(VisibleRange(intent.first, intent.last))
            is ReaderIntent.ChangeSettings -> changeSettings(intent.settings)
            ReaderIntent.ToggleTheme -> changeSettings(currentState.settings.let { it.copy(dark = !it.dark) })
            is ReaderIntent.OpenPopup -> openPopup(intent.popup)
            ReaderIntent.DismissPopup -> dismissPopup()
            is ReaderIntent.SelectCharacter ->
                sendEffect(ReaderEffect.ShowMessage("${intent.character.name}와(과)의 대화 → 04 인물 대화 화면 (미구현)"))
            is ReaderIntent.ToggleLike -> setState { copy(annotations = annotations.toggleLike(intent.paragraphId, intent.text)) }
            is ReaderIntent.SaveMemo ->
                setState { copy(annotations = annotations.withMemo(intent.paragraphId, intent.text, intent.memo)) }
            is ReaderIntent.DeleteAnnotation -> setState { copy(annotations = annotations.filterNot { it.id == intent.id }) }
            is ReaderIntent.OpenShare -> openShare(intent.popup)
            is ReaderIntent.ChangeShareStyle -> {
                shareStyle = intent.style
                setState { copy(share = share?.copy(style = intent.style)) }
            }
            ReaderIntent.DismissShare -> setState { copy(share = null) }
            is ReaderIntent.ReportShareResult -> reportShare(intent.result)
        }
    }

    private fun load() {
        setState { copy(content = ReaderContent.Loading) }
        viewModelScope.launch {
            try {
                val book = repository.openBook(bookId).toReaderBook()
                val position = restorePosition(book)
                setState { copy(content = ReaderContent.Ready(book), position = position) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: DataError.Network) {
                setState { copy(content = ReaderContent.Error("인터넷 연결을 확인해 주세요")) }
            } catch (_: Exception) {
                setState { copy(content = ReaderContent.Error("잠시 뒤 다시 시도해 주세요")) }
            }
        }
    }

    /** 이 기기에 저장한 위치가 먼저고, 없으면 서버의 위치. */
    private suspend fun restorePosition(book: ReaderBook): ReadingPosition {
        preferences.loadPosition(bookId)?.let { return book.positionOf(it.paragraphId, it.offset) }
        return ignoringFailure { repository.currentParagraph(bookId) }?.let { book.positionOf(it) } ?: ReadingPosition()
    }

    private fun movePosition(p: ReadingPosition) {
        if (p == currentState.position) return
        setState { copy(position = p) }
        val book = (currentState.content as? ReaderContent.Ready)?.book ?: return
        val paragraphId = book.paragraphIdAt(p) ?: return
        // 장 제목·구분선 위치면 뒤따르는 문단의 처음으로 저장한다.
        val onParagraph = book.chapters[p.chapter].blocks[p.block].paragraphId != null
        preferences.savePosition(bookId, SavedPosition(paragraphId, if (onParagraph) p.offset else 0))
    }

    private fun changeVisible(range: VisibleRange) {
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

    private fun changeSettings(settings: ReaderSettings) {
        val before = currentState.settings
        setState { copy(settings = settings) }
        // 글자 배치가 바뀌면 팝업이 가리키던 문단의 위치도 바뀐다.
        if (settings.copy(dark = before.dark) != before) dismissPopup()
        preferences.saveSettings(settings)
    }

    private fun dismissPopup() {
        characterJob?.cancel()
        if (currentState.popup != null) setState { copy(popup = null) }
    }

    private fun openPopup(popup: PopupState) {
        characterJob?.cancel()
        setState { copy(popup = popup) }
        characterJob =
            viewModelScope.launch {
                // 서버는 읽은 곳까지의 인물만 알려 주므로 위치를 먼저 올린다.
                uploadProgress()
                val characters = ignoringFailure { repository.characters(bookId, popup.sentenceId) }
                val result =
                    if (characters == null) PopupCharacters.Failed else PopupCharacters.Loaded(characters.filter { it.inScene })
                setState {
                    if (this.popup?.paragraphId == popup.paragraphId) copy(popup = this.popup.copy(characters = result)) else this
                }
            }
    }

    private fun openShare(popup: PopupState) {
        val book = (currentState.content as? ReaderContent.Ready)?.book ?: return
        val number = chapterNumberOf(popup.paragraphId)
        val label =
            when (number) {
                null -> book.title
                0 -> "Prologue"
                else -> "Chapter ${number.toString().padStart(2, '0')}"
            }
        dismissPopup()
        setState {
            copy(
                share =
                    ShareState(
                        paragraphId = popup.paragraphId,
                        text = popup.text,
                        bookTitle = book.title,
                        author = book.author.ifBlank { null },
                        chapterLabel = label,
                        style = shareStyle,
                    ),
            )
        }
    }

    private fun reportShare(result: ShareResult) {
        val message =
            when (result) {
                ShareResult.Saved -> "사진에 저장했어요"
                ShareResult.SaveUnavailable -> "이 기기에서는 바로 저장할 수 없어요. 공유하기로 저장해 주세요"
                ShareResult.Failed -> "카드를 만들지 못했어요. 다시 시도해 주세요"
            }
        if (result == ShareResult.Saved) setState { copy(share = null) }
        sendEffect(ReaderEffect.ShowMessage(message))
    }

    private fun List<Annotation>.toggleLike(
        paragraphId: String,
        text: String,
    ): List<Annotation> {
        val existing = firstOrNull { it.paragraphId == paragraphId } ?: return this + Annotation(newId(), paragraphId, text, liked = true)
        return map { if (it.id == existing.id) it.copy(liked = !it.liked) else it }.filterNot { it.isEmpty }
    }

    private fun List<Annotation>.withMemo(
        paragraphId: String,
        text: String,
        memo: String,
    ): List<Annotation> {
        val value = memo.trim().ifBlank { null }
        val existing = firstOrNull { it.paragraphId == paragraphId }
        if (existing == null) return if (value == null) this else this + Annotation(newId(), paragraphId, text, memo = value)
        return map { if (it.id == existing.id) it.copy(memo = value) else it }.filterNot { it.isEmpty }
    }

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
