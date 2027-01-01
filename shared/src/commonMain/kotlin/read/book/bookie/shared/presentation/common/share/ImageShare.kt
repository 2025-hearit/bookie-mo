package read.book.bookie.shared.presentation.common.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** 만든 이미지를 기기의 공유 시트로 보내거나 사진 앱에 저장한다. */
interface ImageShareLauncher {
    /**
     * 시스템 공유 시트(인스타그램, 메시지 등)를 띄운다.
     *
     * 인스타그램을 고르면 [png] 대신 세로 화면을 꽉 채우는 [storyPng] 를 보낸다.
     */
    suspend fun share(
        png: ByteArray,
        storyPng: ByteArray,
        fileName: String,
    )

    /** 인스타그램이 깔려 있어 [shareToInstagramStory] 를 쓸 수 있는지. */
    fun canShareToInstagramStory(): Boolean

    /**
     * 공유 시트 없이 인스타그램 스토리 편집 화면을 바로 연다.
     *
     * @param backgroundPng 화면을 꽉 채우는 배경
     * @param stickerPng 배경 위에서 옮기거나 키울 수 있는 카드
     * @return 인스타그램을 열지 못하면 false
     */
    suspend fun shareToInstagramStory(
        backgroundPng: ByteArray,
        stickerPng: ByteArray,
        fileName: String,
    ): Boolean

    /** 사진 앱에 저장한다. */
    suspend fun saveToPhotos(
        png: ByteArray,
        fileName: String,
    ): SaveResult
}

/** Meta 앱 ID. 스토리로 바로 넘길 때 꼭 필요하다. 비밀 값이 아니다. */
internal const val META_APP_ID = "1457676356130933"

enum class SaveResult {
    Saved,

    /** 이 기기에서는 바로 저장할 수 없다 (Android 9 이하). */
    Unavailable,

    /** 저장하려 했지만 실패했다 (권한 거부, 저장 공간 부족 등). */
    Failed,
}

@Composable
expect fun rememberImageShareLauncher(): ImageShareLauncher

expect fun ImageBitmap.toPngBytes(): ByteArray
