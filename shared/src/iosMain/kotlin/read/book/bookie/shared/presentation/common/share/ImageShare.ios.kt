package read.book.bookie.shared.presentation.common.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberImageShareLauncher(): ImageShareLauncher = remember { IosImageShareLauncher }

actual fun ImageBitmap.toPngBytes(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)) { "PNG 로 만들 수 없음" }.bytes

private object IosImageShareLauncher : ImageShareLauncher {
    override suspend fun share(
        png: ByteArray,
        fileName: String,
    ) {
        val image = png.toUIImage() ?: return
        val top = topViewController() ?: return
        val sheet = UIActivityViewController(activityItems = listOf(image), applicationActivities = null)
        // iPad 는 팝오버 기준 뷰가 없으면 죽는다.
        sheet.popoverPresentationController?.sourceView = top.view
        top.presentViewController(sheet, animated = true, completion = null)
    }

    /** Info.plist 의 NSPhotoLibraryAddUsageDescription 으로 권한을 묻는다. */
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun saveToPhotos(
        png: ByteArray,
        fileName: String,
    ): Boolean {
        val image = png.toUIImage() ?: return false
        UIImageWriteToSavedPhotosAlbum(image, null, null, null)
        return true
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun ByteArray.toUIImage(): UIImage? {
        val data = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
        return UIImage.imageWithData(data)
    }

    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}
