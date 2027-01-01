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

    /** 사진 앱에 저장한다. */
    suspend fun saveToPhotos(
        png: ByteArray,
        fileName: String,
    ): SaveResult
}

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
