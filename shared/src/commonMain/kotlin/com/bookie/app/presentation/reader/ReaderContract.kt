package com.bookie.app.presentation.reader

import com.bookie.app.domain.book.BookCharacter
import com.bookie.app.domain.reader.ReaderSettings

/** 리더 화면의 상태 전체 */
internal data class ReaderUiState(
    val content: ReaderContent = ReaderContent.Loading,
    val settings: ReaderSettings = ReaderSettings(),
    val annotations: List<Annotation> = emptyList(),
    val popup: PopupState? = null,
    /** 마지막 읽은 위치. 설정이 바뀌어 페이지를 다시 나눌 때 여기로 돌아온다. */
    val position: ReadingPosition = ReadingPosition(),
)

internal sealed interface ReaderContent {
    data object Loading : ReaderContent

    data class Error(val message: String) : ReaderContent

    data class Ready(val book: ReaderBook) : ReaderContent
}

/** 리더 화면이 보내는 입력 */
internal sealed interface ReaderIntent {
    data object Load : ReaderIntent

    /** 페이지를 넘기거나 스크롤해서 지금 위치가 바뀌었다. */
    data class MovePosition(val position: ReadingPosition) : ReaderIntent

    /** 화면에 보이는 첫 문단과 마지막 문단이 바뀌었다. 잠시 머물면 서버에 올린다. */
    data class ChangeVisibleParagraphs(val first: String, val last: String) : ReaderIntent

    data class ChangeSettings(val settings: ReaderSettings) : ReaderIntent

    data object ToggleTheme : ReaderIntent

    /** 문단을 길게 눌렀다. */
    data class OpenPopup(val popup: PopupState) : ReaderIntent

    data object DismissPopup : ReaderIntent

    data class SelectCharacter(val character: BookCharacter) : ReaderIntent

    data class ToggleLike(val paragraphId: String, val text: String) : ReaderIntent

    /** 빈 메모를 보내면 메모를 지운다. */
    data class SaveMemo(val paragraphId: String, val text: String, val memo: String) : ReaderIntent

    data class DeleteAnnotation(val id: String) : ReaderIntent
}

/** 한 번만 처리할 일 */
internal sealed interface ReaderEffect {
    data class ShowMessage(val text: String) : ReaderEffect
}
