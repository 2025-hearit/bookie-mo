package read.book.bookie.shared.presentation.reader

import androidx.lifecycle.viewModelScope
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.reader.AnnotationRepository
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.domain.reader.SavedPosition
import read.book.bookie.shared.presentation.common.mvi.MviViewModel
import read.book.bookie.shared.presentation.reader.share.speakerOf
import read.book.bookie.shared.domain.reader.SavedAnnotation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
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
    private val annotationRepository: AnnotationRepository,
    /** 화면이 닫혀도 끝내야 하는 업로드에 쓴다. */
    private val appScope: CoroutineScope,
) : MviViewModel<ReaderUiState, ReaderIntent, ReaderEffect>(
        ReaderUiState(
            settings = preferences.loadSettings(),
            bookmarks = preferences.loadBookmarks(bookId),
            annotations = preferences.loadAnnotations(bookId).map { it.toUi() },
        ),
    ) {
    private data class VisibleRange(val first: String, val last: String)

    private var visible: VisibleRange? = null
    private var uploaded: VisibleRange? = null
    private val uploadLock = Mutex()
    private var uploadJob: Job? = null
    private var characterJob: Job? = null

    /** 문장마다 서버의 좋아요·메모 id. 서버와 맞출 때만 쓰므로 기기에는 저장하지 않는다. */
    private class RemoteIds(var like: String? = null, var memo: String? = null)

    private val remote = mutableMapOf<String, RemoteIds>()
    private val annotationLock = Mutex()

    /** 마지막으로 고른 카드 스타일. 다음에 시트를 열 때 그대로 쓴다. */
    private var shareStyle = ShareCardStyle.Night

    /** 마지막으로 고른 판화 색. 고른 적이 없으면 null 이고, 리더 테마에 맞춘다. */
    private var shareTone: ShareCardTone? = null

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
                sendEffect(ReaderEffect.CharacterChatUnavailable(intent.character.name))
            is ReaderIntent.ToggleLike -> {
                saveAnnotations(currentState.annotations.toggleLike(intent.paragraphId, intent.sentenceId, intent.text))
                pushAnnotation(intent.sentenceId, memoChanged = false)
            }
            is ReaderIntent.SaveMemo -> {
                saveAnnotations(currentState.annotations.withMemo(intent.paragraphId, intent.sentenceId, intent.text, intent.memo))
                pushAnnotation(intent.sentenceId, memoChanged = true)
            }
            is ReaderIntent.DeleteAnnotation -> {
                val target = currentState.annotations.firstOrNull { it.id == intent.id } ?: return
                saveAnnotations(currentState.annotations - target)
                pushAnnotation(target.sentenceId, memoChanged = false)
            }
            is ReaderIntent.ToggleBookmark -> toggleBookmark(intent.start, intent.end)
            is ReaderIntent.RemoveBookmark -> saveBookmarks(currentState.bookmarks - intent.bookmark)
            ReaderIntent.MarkReturnPoint -> setState { copy(returnPoint = returnPoint ?: position) }
            ReaderIntent.ClearReturnPoint -> setState { copy(returnPoint = null) }
            ReaderIntent.Leave -> leave()
            is ReaderIntent.OpenShare -> openShare(intent.popup)
            is ReaderIntent.ChangeShareStyle -> {
                shareStyle = intent.style
                setState { copy(share = share?.copy(style = intent.style)) }
            }
            is ReaderIntent.ChangeShareTone -> {
                shareTone = intent.tone
                setState { copy(share = share?.copy(tone = intent.tone)) }
            }
            is ReaderIntent.ChangeShareCharacter -> setState { copy(share = share?.copy(character = intent.character)) }
            ReaderIntent.DismissShare -> setState { copy(share = null) }
            is ReaderIntent.ReportShareResult -> sendEffect(ReaderEffect.ShareReported(intent.result))
        }
    }

    private fun load() {
        setState { copy(content = ReaderContent.Loading) }
        viewModelScope.launch {
            try {
                val book = repository.openBook(bookId).toReaderBook()
                val position = restorePosition(book)
                setState { copy(content = ReaderContent.Ready(book), position = position) }
                syncAnnotations(book)
            } catch (e: CancellationException) {
                throw e
            } catch (_: DataError.Network) {
                setState { copy(content = ReaderContent.Error(LoadError.Network)) }
            } catch (_: Exception) {
                setState { copy(content = ReaderContent.Error(LoadError.Unknown)) }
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
        preferences.savePosition(bookId, book.savedPositionAt(p) ?: return)
    }

    /** 장 제목·구분선 위치면 뒤따르는 문단의 처음으로 저장한다. */
    private fun ReaderBook.savedPositionAt(p: ReadingPosition): SavedPosition? {
        val paragraphId = paragraphIdAt(p) ?: return null
        val onParagraph = chapters[p.chapter].blocks.getOrNull(p.block)?.paragraphId != null
        return SavedPosition(paragraphId, if (onParagraph) p.offset else 0)
    }

    private fun toggleBookmark(
        start: ReadingPosition,
        end: ReadingPosition?,
    ) {
        val book = (currentState.content as? ReaderContent.Ready)?.book ?: return
        val here = currentState.bookmarks.filter { book.positionOf(it.paragraphId, it.offset).isWithin(start, end) }
        if (here.isNotEmpty()) {
            saveBookmarks(currentState.bookmarks - here.toSet())
        } else {
            val mark = book.savedPositionAt(start) ?: return
            saveBookmarks(currentState.bookmarks + mark)
        }
    }

    /**
     * 서버의 좋아요·메모를 받아 화면에 맞춘다. 서버에 있는 문장은 서버 것이 기준이다.
     * 서버에 없고 기기에만 있는 것은 서버 연결 전에 남긴 것이라 올린다.
     */
    private suspend fun syncAnnotations(book: ReaderBook) =
        annotationLock.withLock {
            val server = ignoringFailure { annotationRepository.annotations(bookId) } ?: return@withLock
            remote.clear()
            val local = currentState.annotations
            val merged = linkedMapOf<String, Annotation>()
            for (a in server) {
                val ids = remote.getOrPut(a.sentenceId) { RemoteIds() }
                val base =
                    merged[a.sentenceId]
                        ?: local.firstOrNull { it.sentenceId == a.sentenceId }?.copy(liked = false, memo = null)
                        ?: Annotation(newId(), paragraphIdOf(a.sentenceId), a.sentenceId, book.sentenceText(a.sentenceId).orEmpty())
                merged[a.sentenceId] =
                    if (a.isLike) {
                        ids.like = a.id
                        base.copy(liked = true)
                    } else {
                        ids.memo = a.id
                        base.copy(memo = a.memo)
                    }
            }
            val localOnly = local.filter { it.sentenceId !in merged }
            saveAnnotations(merged.values.toList() + localOnly)
            localOnly.forEach { pushLocked(it.sentenceId, memoChanged = true) }
        }

    /** 화면이 닫혀도 끝까지 올리도록 앱 스코프에서 한다. */
    private fun pushAnnotation(
        sentenceId: String,
        memoChanged: Boolean,
    ) {
        appScope.launch { annotationLock.withLock { pushLocked(sentenceId, memoChanged) } }
    }

    /**
     * 그 문장의 지금 상태(좋아요 여부, 메모)에 서버를 맞춘다. 늘 최신 상태를 보고 맞추므로 연달아 눌러도 순서가 꼬이지 않는다.
     * shortcut: 실패하면 다시 시도하지 않는다. 기기에만 남은 것은 다음에 책을 열 때 올리지만, 지우기에 실패한 것은 다음에 열면 서버 것으로 되살아난다. 오프라인 쓰기가 잦아지면 대기열로 바꾼다.
     */
    private suspend fun pushLocked(
        sentenceId: String,
        memoChanged: Boolean,
    ) {
        val a = currentState.annotations.firstOrNull { it.sentenceId == sentenceId }
        val ids = remote.getOrPut(sentenceId) { RemoteIds() }
        ignoringFailure {
            val likeId = ids.like
            if (a?.liked == true && likeId == null) ids.like = annotationRepository.like(bookId, sentenceId, a.text)
            if (a?.liked != true && likeId != null) {
                annotationRepository.delete(likeId)
                ids.like = null
            }
            val memo = a?.memo
            val memoId = ids.memo
            when {
                memo == null && memoId != null -> {
                    annotationRepository.delete(memoId)
                    ids.memo = null
                }
                memo != null && memoId == null -> ids.memo = annotationRepository.createMemo(bookId, sentenceId, a.text, memo)
                memo != null && memoId != null && memoChanged -> annotationRepository.updateMemo(memoId, memo)
            }
        }
    }

    private fun saveAnnotations(annotations: List<Annotation>) {
        setState { copy(annotations = annotations) }
        preferences.saveAnnotations(bookId, annotations.map { it.toSaved() })
    }

    /** 디바운스를 기다리지 않고 남은 위치를 바로 올린다. viewModelScope 는 곧 취소되므로 앱 스코프에서 한다. */
    private fun leave() {
        uploadJob?.cancel()
        appScope.launch { uploadProgress() }
    }

    private fun saveBookmarks(bookmarks: List<SavedPosition>) {
        setState { copy(bookmarks = bookmarks) }
        preferences.saveBookmarks(bookId, bookmarks)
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
                    if (this.popup?.sentenceId == popup.sentenceId) copy(popup = this.popup.copy(characters = result)) else this
                }
            }
    }

    private fun openShare(popup: PopupState) {
        val book = (currentState.content as? ReaderContent.Ready)?.book ?: return
        val number = chapterNumberOf(popup.paragraphId)
        dismissPopup()
        setState {
            copy(
                share =
                    ShareState(
                        bookId = book.id,
                        paragraphId = popup.paragraphId,
                        sentences = book.sentencesOf(popup.paragraphId, popup.sentenceId).ifEmpty { listOf(popup.text) },
                        bookTitle = book.title,
                        author = book.author.ifBlank { null },
                        chapterNumber = number,
                        style = shareStyle,
                        tone = shareTone ?: if (settings.dark) ShareCardTone.Ink else ShareCardTone.Paper,
                        character = book.speakerOf(popup.paragraphId, popup.sentenceId),
                    ),
            )
        }
    }

    private fun List<Annotation>.toggleLike(
        paragraphId: String,
        sentenceId: String,
        text: String,
    ): List<Annotation> {
        val existing =
            firstOrNull { it.sentenceId == sentenceId }
                ?: return this + Annotation(newId(), paragraphId, sentenceId, text, liked = true)
        return map { if (it.id == existing.id) it.copy(liked = !it.liked) else it }.filterNot { it.isEmpty }
    }

    private fun List<Annotation>.withMemo(
        paragraphId: String,
        sentenceId: String,
        text: String,
        memo: String,
    ): List<Annotation> {
        val value = memo.trim().ifBlank { null }
        val existing = firstOrNull { it.sentenceId == sentenceId }
        if (existing == null) return if (value == null) this else this + Annotation(newId(), paragraphId, sentenceId, text, memo = value)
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

/** `c1-p003-s2` → `c1-p003` */
private fun paragraphIdOf(sentenceId: String): String = sentenceId.substringBeforeLast("-s")

private fun ReaderBook.sentenceText(sentenceId: String): String? {
    val paragraph = paragraph(paragraphIdOf(sentenceId)) ?: return null
    val range = paragraph.sentences.firstOrNull { it.id == sentenceId } ?: return null
    return paragraph.text.substring(range.start, range.end)
}

private fun SavedAnnotation.toUi() = Annotation(id, paragraphId, sentenceId, text, liked, memo)

private fun Annotation.toSaved() = SavedAnnotation(id, paragraphId, sentenceId, text, liked, memo)
