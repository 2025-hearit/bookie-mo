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
import platform.Foundation.NSDate
import platform.Foundation.NSItemProvider
import platform.Foundation.NSItemProviderWritingProtocol
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.dateWithTimeIntervalSinceNow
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
import platform.UIKit.UIPasteboard
import platform.UIKit.UIPasteboardOptionExpirationDate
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

    /** Info.plist 의 LSApplicationQueriesSchemes 에 instagram-stories 가 있어야 true 가 나온다. */
    override fun canShareToInstagramStory(): Boolean = UIApplication.sharedApplication.canOpenURL(storyUrl)

    /** 인스타그램은 이미지를 클립보드로 받는다. 남지 않게 5분 뒤 지워지도록 한다. */
    override suspend fun shareToInstagramStory(
        backgroundPng: ByteArray,
        stickerPng: ByteArray,
        fileName: String,
    ): Boolean {
        if (!canShareToInstagramStory()) return false
        UIPasteboard.generalPasteboard.setItems(
            listOf(
                mapOf<Any?, Any>(
                    "com.instagram.sharedSticker.backgroundImage" to backgroundPng.toNSData(),
                    "com.instagram.sharedSticker.stickerImage" to stickerPng.toNSData(),
                ),
            ),
            options = mapOf<Any?, Any>(UIPasteboardOptionExpirationDate to NSDate.dateWithTimeIntervalSinceNow(300.0)),
        )
        return suspendCancellableCoroutine { cont ->
            UIApplication.sharedApplication.openURL(storyUrl, options = emptyMap<Any?, Any>()) { opened ->
                if (cont.isActive) cont.resume(opened)
            }
        }
    }

    private val storyUrl get() = NSURL(string = "instagram-stories://share?source_application=$META_APP_ID")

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
    private fun ByteArray.toNSData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

    private fun ByteArray.toUIImage(): UIImage? = UIImage.imageWithData(toNSData())

    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}
