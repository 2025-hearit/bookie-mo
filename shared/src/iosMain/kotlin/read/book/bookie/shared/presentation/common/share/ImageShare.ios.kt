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
import platform.Foundation.NSItemProvider
import platform.Foundation.NSItemProviderWritingProtocol
import platform.Foundation.create
import platform.LinkPresentation.LPLinkMetadata
import platform.Photos.PHAssetChangeRequest
import platform.Photos.PHPhotoLibrary
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import platform.UIKit.UIActivityItemSourceProtocol
import platform.UIKit.UIActivityType
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController
import platform.darwin.NSObject

@Composable
actual fun rememberImageShareLauncher(): ImageShareLauncher = remember { IosImageShareLauncher }

actual fun ImageBitmap.toPngBytes(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)) { "PNG 로 만들 수 없음" }.bytes

/** 고른 앱에 맞는 이미지를 넘긴다. 인스타그램에는 스토리용, 나머지에는 카드. */
private class CardItemSource(
    private val card: UIImage,
    private val story: UIImage,
) : NSObject(),
    UIActivityItemSourceProtocol {
    override fun activityViewControllerPlaceholderItem(activityViewController: UIActivityViewController): Any = card

    override fun activityViewController(
        activityViewController: UIActivityViewController,
        itemForActivityType: UIActivityType,
    ): Any? = if (itemForActivityType?.startsWith("com.burbn.instagram") == true) story else card

    /** 공유 시트 위쪽 미리보기. UIKit 바인딩은 LPLinkMetadata 를 전방 선언으로만 알아서 캐스팅이 필요하다. */
    @Suppress("CAST_NEVER_SUCCEEDS")
    @OptIn(ExperimentalForeignApi::class)
    override fun activityViewControllerLinkMetadata(
        activityViewController: UIActivityViewController,
    ): objcnames.classes.LPLinkMetadata? {
        val metadata = LPLinkMetadata()
        metadata.title = "Bookie"
        metadata.imageProvider = NSItemProvider(`object` = card as NSItemProviderWritingProtocol)
        return metadata as objcnames.classes.LPLinkMetadata
    }
}

private object IosImageShareLauncher : ImageShareLauncher {
    override suspend fun share(
        png: ByteArray,
        storyPng: ByteArray,
        fileName: String,
    ) {
        val image = png.toUIImage() ?: return
        val story = storyPng.toUIImage() ?: return
        val top = topViewController() ?: return
        val sheet = UIActivityViewController(activityItems = listOf(CardItemSource(image, story)), applicationActivities = null)
        // iPad 는 팝오버 기준 뷰가 없으면 죽는다.
        sheet.popoverPresentationController?.sourceView = top.view
        top.presentViewController(sheet, animated = true, completion = null)
    }

    /** Info.plist 의 NSPhotoLibraryAddUsageDescription 으로 권한을 묻는다. 권한을 거부하면 completion 이 실패로 온다. */
    override suspend fun saveToPhotos(
        png: ByteArray,
        fileName: String,
    ): SaveResult {
        val image = png.toUIImage() ?: return SaveResult.Failed
        return suspendCancellableCoroutine { cont ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                { PHAssetChangeRequest.creationRequestForAssetFromImage(image) },
            ) { success, _ ->
                if (cont.isActive) cont.resume(if (success) SaveResult.Saved else SaveResult.Failed)
            }
        }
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
