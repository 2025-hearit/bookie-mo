package read.book.bookie.shared.presentation.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.utils.io.readBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.readByteArray
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.koin.compose.koinInject
import read.book.bookie.shared.di.PlainClient

private const val MAX_CONVERSATION_IMAGE_BYTES = 5 * 1024 * 1024L

@Composable
internal fun rememberConversationImage(url: String?): ImageBitmap? {
    if (url.isNullOrBlank() || LocalInspectionMode.current) return null
    val client = koinInject<HttpClient>(qualifier = PlainClient)
    // 새 URL을 받으면 이전 인물 사진이 잠깐 나타나지 않도록 상태도 교체한다.
    return key(url) {
        produceState<ImageBitmap?>(initialValue = null) {
            value =
                withContext(Dispatchers.IO) {
                    try {
                        val imageUrl = Url(url)
                        if (imageUrl.protocol != URLProtocol.HTTPS || imageUrl.host.isBlank()) return@withContext null
                        client.prepareGet(imageUrl).execute { response ->
                            val bytes =
                                response
                                    .bodyAsChannel()
                                    .readBuffer(MAX_CONVERSATION_IMAGE_BYTES + 1)
                                    .readByteArray()
                            if (bytes.size > MAX_CONVERSATION_IMAGE_BYTES) null else bytes.decodeToImageBitmap()
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null // 네트워크·이미지 디코딩 실패 시 로컬 아바타를 유지한다.
                    }
                }
        }.value
    }
}
