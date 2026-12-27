package read.book.bookie.shared.presentation.common.share

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

@Composable
actual fun rememberImageShareLauncher(): ImageShareLauncher {
    val context = LocalContext.current
    return remember(context) { AndroidImageShareLauncher(context) }
}

actual fun ImageBitmap.toPngBytes(): ByteArray =
    ByteArrayOutputStream().use { out ->
        asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
        out.toByteArray()
    }

/** 공유는 앱 캐시의 파일을 FileProvider 로 넘긴다. authority 는 androidApp 매니페스트의 `<패키지>.fileprovider`. */
private class AndroidImageShareLauncher(private val context: Context) : ImageShareLauncher {
    override suspend fun share(
        png: ByteArray,
        storyPng: ByteArray,
        fileName: String,
    ) {
        val (uri, storyUri) =
            withContext(Dispatchers.IO) {
                deleteOldImages()
                cacheUri(fileName, png) to cacheUri("story-$fileName", storyPng)
            }
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        // 인스타그램을 고르면 EXTRA_STREAM 만 스토리용 이미지로 바뀐다. clipData 에는 없는 파일이라 읽기 권한을 따로 준다(매니페스트의 queries 필요).
        // 인스타그램이 없거나 권한을 줄 수 없으면 바꾸지 않고 카드를 그대로 보낸다.
        val canReplace =
            runCatching {
                context.packageManager.getPackageInfo(INSTAGRAM, 0)
                context.grantUriPermission(INSTAGRAM, storyUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
        val forInstagram = Bundle().apply { putParcelable(Intent.EXTRA_STREAM, storyUri) }
        val chooser =
            Intent.createChooser(send, null).apply {
                if (canReplace) putExtra(Intent.EXTRA_REPLACEMENT_EXTRAS, Bundle().apply { putBundle(INSTAGRAM, forInstagram) })
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
    }

    override fun canShareToInstagramStory(): Boolean =
        context.packageManager.resolveActivity(storyIntent().setType(STORY_MIME), 0) != null

    override suspend fun shareToInstagramStory(
        backgroundPng: ByteArray,
        stickerPng: ByteArray,
        fileName: String,
    ): Boolean {
        val (background, sticker) =
            withContext(Dispatchers.IO) {
                deleteOldImages()
                cacheUri("background-$fileName", backgroundPng) to cacheUri(fileName, stickerPng)
            }
        val intent =
            storyIntent().apply {
                setDataAndType(background, STORY_MIME)
                putExtra("source_application", META_APP_ID)
                putExtra("interactive_asset_uri", sticker)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return runCatching {
            // 인텐트의 읽기 권한은 배경에만 붙어서 카드에는 따로 준다.
            context.grantUriPermission(INSTAGRAM, sticker, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
        }.isSuccess
    }

    private fun storyIntent() = Intent("com.instagram.share.ADD_TO_STORY").setPackage(INSTAGRAM)

    /** 받는 앱이 아직 읽고 있을 수 있어서 하루가 지난 이미지만 지운다. */
    private fun deleteOldImages() {
        val limit = System.currentTimeMillis() - KEEP_MS
        File(context.cacheDir, SHARE_DIR).listFiles()?.filter { it.lastModified() < limit }?.forEach { it.delete() }
    }

    private fun cacheUri(
        fileName: String,
        png: ByteArray,
    ): Uri {
        val file = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }.resolve(fileName).apply { writeBytes(png) }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /** Android 10 미만은 저장소 권한이 필요해서 저장하지 않는다(공유 시트로 저장할 수 있다). */
    override suspend fun saveToPhotos(
        png: ByteArray,
        fileName: String,
    ): SaveResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return SaveResult.Unavailable
        return withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Bookie")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext SaveResult.Failed
            runCatching {
                resolver.openOutputStream(uri)?.use { it.write(png) } ?: error("열 수 없음")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            }.onFailure { resolver.delete(uri, null, null) }
                .fold(onSuccess = { SaveResult.Saved }, onFailure = { SaveResult.Failed })
        }
    }

    private companion object {
        const val SHARE_DIR = "shared"
        const val STORY_MIME = "image/*"
        const val KEEP_MS = 24 * 60 * 60 * 1000L
        const val INSTAGRAM = "com.instagram.android"
    }
}
