package read.book.bookie.shared.presentation.reader

import read.book.bookie.shared.domain.book.BookCharacter
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.domain.reader.SavedPosition
import read.book.bookie.shared.presentation.reader.share.ShareCharacter

/** 리더 화면의 상태 전체 */
internal data class ReaderUiState(
    val content: ReaderContent = ReaderContent.Loading,
    val settings: ReaderSettings = ReaderSettings(),
    val annotations: List<Annotation> = emptyList(),
    val popup: PopupState? = null,
    /** 문장 카드 시트. 열려 있지 않으면 null */
    val share: ShareState? = null,
    /** 마지막 읽은 위치. 설정이 바뀌어 페이지를 다시 나눌 때 여기로 돌아온다. */
    val position: ReadingPosition = ReadingPosition(),
    /** 목차·검색·책갈피·진행 바로 이동하기 전에 읽던 곳. 「읽던 곳으로」를 띄운다. */
    val returnPoint: ReadingPosition? = null,
    /** 이 기기에 저장한 책갈피. 꽂은 순서대로. */
    val bookmarks: List<SavedPosition> = emptyList(),
) {
    /** 책을 아직 못 열었으면 null */
    val progress: ReadingProgress?
        get() = (content as? ReaderContent.Ready)?.book?.progressAt(position)
}

internal sealed interface ReaderContent {
    data object Loading : ReaderContent

    /** 문구는 화면이 [reason] 에 맞춰 고른다. */
    data class Error(val reason: LoadError) : ReaderContent

    data class Ready(val book: ReaderBook) : ReaderContent
}

internal enum class LoadError { Network, Unknown }

/** 리더 화면이 보내는 입력 */
internal sealed interface ReaderIntent {
    data object Load : ReaderIntent

    /** 페이지를 넘기거나 스크롤해서 지금 위치가 바뀌었다. */
    data class MovePosition(val position: ReadingPosition) : ReaderIntent

    /** 화면에 보이는 첫 문단과 마지막 문단이 바뀌었다. 잠시 머물면 서버에 올린다. */
    data class ChangeVisibleParagraphs(val first: String, val last: String) : ReaderIntent

    data class ChangeSettings(val settings: ReaderSettings) : ReaderIntent

    data object ToggleTheme : ReaderIntent

    /** 문장을 길게 눌렀다. */
    data class OpenPopup(val popup: PopupState) : ReaderIntent

    data object DismissPopup : ReaderIntent

    data class SelectCharacter(val character: BookCharacter) : ReaderIntent

    data class ToggleLike(val paragraphId: String, val sentenceId: String, val text: String) : ReaderIntent

    /** 빈 메모를 보내면 메모를 지운다. */
    data class SaveMemo(val paragraphId: String, val sentenceId: String, val text: String, val memo: String) : ReaderIntent

    data class DeleteAnnotation(val id: String) : ReaderIntent

    /**
     * 지금 화면([start] 부터 [end] 전까지)에 책갈피가 있으면 빼고, 없으면 [start] 에 꽂는다.
     * [end] 는 다음 페이지의 시작. 마지막 페이지면 null.
     */
    data class ToggleBookmark(val start: ReadingPosition, val end: ReadingPosition?) : ReaderIntent

    data class RemoveBookmark(val bookmark: SavedPosition) : ReaderIntent

    /**
     * 목차·검색·책갈피·진행 바로 멀리 이동하기 직전이다. 지금 위치를 「읽던 곳」으로 남긴다.
     * 이미 남긴 곳이 있으면 그대로 둔다. 여러 번 옮겨 다녀도 처음 읽던 곳으로 돌아가게.
     */
    data object MarkReturnPoint : ReaderIntent

    /** 「읽던 곳으로」를 눌렀거나 닫았다. */
    data object ClearReturnPoint : ReaderIntent

    /** 리더를 떠난다. 아직 못 올린 읽던 위치를 화면이 닫혀도 끝까지 올린다. */
    data object Leave : ReaderIntent

    /** 팝업의 「공유」: 팝업을 닫고 문장 카드 시트를 연다. */
    data class OpenShare(val popup: PopupState) : ReaderIntent

    data class ChangeShareStyle(val style: ShareCardStyle) : ReaderIntent

    /** 판화 카드의 색을 바꾼다. */
    data class ChangeShareTone(val tone: ShareCardTone) : ReaderIntent

    data class ChangeShareCharacter(val character: ShareCharacter) : ReaderIntent

    data object DismissShare : ReaderIntent

    /** 저장·공유를 마쳤다. 결과에 맞는 안내를 띄운다. */
    data class ReportShareResult(val result: ShareResult) : ReaderIntent
}

/** 문장 카드에 들어갈 내용 */
internal data class ShareState(
    /** 카드의 색과 고를 수 있는 인물을 정한다. */
    val bookId: String,
    val paragraphId: String,
    /** 누른 문장부터 문단 끝까지의 문장들. 카드에는 앞에서부터 들어가는 만큼만 넣는다. */
    val sentences: List<String>,
    val bookTitle: String,
    val author: String?,
    /** 장 번호. 0 은 프롤로그, null 이면 장을 모른다(작가만 보여 준다). 문구는 화면이 만든다. */
    val chapterNumber: Int?,
    val style: ShareCardStyle = ShareCardStyle.Night,
    /** 판화 카드의 색. 다른 스타일에는 쓰지 않는다. */
    val tone: ShareCardTone = ShareCardTone.Paper,
    /** 카드에 나오는 인물. 처음에는 문장을 말한 인물이다. 인물이 없는 책이면 null */
    val character: ShareCharacter? = null,
)

internal enum class ShareCardStyle {
    Night,
    Marker,
    Woodcut,
}

/** 판화 카드의 색: 종이, 먹, 책 색 */
internal enum class ShareCardTone {
    Paper,
    Ink,
    Book,
}

internal enum class ShareResult {
    Saved,

    /** 이 기기에서는 바로 저장할 수 없다 (Android 9 이하). */
    SaveUnavailable,

    /** 사진 앱에 저장하지 못했다 (권한 거부, 저장 공간 부족 등). */
    SaveFailed,

    /** 카드 이미지를 만들지 못했다. */
    Failed,
}

/** 한 번만 처리할 일 */
internal sealed interface ReaderEffect {
    /** 인물 대화 화면이 아직 없어서 안내만 한다. */
    data class CharacterChatUnavailable(val name: String) : ReaderEffect

    /** 문장 카드 저장·공유 결과 안내. 문구는 화면이 [result] 에 맞춰 고른다. */
    data class ShareReported(val result: ShareResult) : ReaderEffect
}
