package read.book.bookie.shared.presentation.common.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** 만든 이미지를 기기의 공유 시트로 보내거나 사진 앱에 저장한다. */
interface ImageShareLauncher {
    /** 시스템 공유 시트(인스타그램 스토리, 메시지 등)를 띄운다. */
    suspend fun share(
        png: ByteArray,
        fileName: String,
    )

    /** 사진 앱에 저장한다. 저장하지 못하면 false */
    suspend fun saveToPhotos(
        png: ByteArray,
        fileName: String,
    ): Boolean
}

@Composable
expect fun rememberImageShareLauncher(): ImageShareLauncher

expect fun ImageBitmap.toPngBytes(): ByteArray
