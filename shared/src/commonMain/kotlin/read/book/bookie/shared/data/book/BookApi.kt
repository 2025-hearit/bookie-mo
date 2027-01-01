package read.book.bookie.shared.data.book

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * @param client 토큰을 붙이는 클라이언트
 * @param fileClient 토큰을 붙이지 않는 클라이언트 (장 파일의 서명 URL)
 */
internal class BookApi(
    private val client: HttpClient,
    private val fileClient: HttpClient,
) {
    suspend fun libraryBooks(): List<LibraryReadingBookDto> = client.get("v1/books").body()

    suspend fun book(bookId: String): BookDto = client.get("v1/books/$bookId").body()

    suspend fun chapterFile(url: String): ByteArray = fileClient.get(url).body()

    suspend fun progress(bookId: String): ProgressDto? =
        try {
            client.get("v1/books/$bookId/progress").body()
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.NotFound) null else throw e
        }

    suspend fun putProgress(
        bookId: String,
        paragraphId: String,
    ) {
        client.put("v1/books/$bookId/progress") {
            contentType(ContentType.Application.Json)
            setBody(PositionRequest(paragraphId))
        }
    }

    suspend fun characters(
        bookId: String,
        sentenceId: String,
    ): CharacterListDto = client.get("v1/books/$bookId/characters") { parameter("sentence", sentenceId) }.body()
}

@Serializable
internal data class LibraryReadingBookDto(
    val book: String,
    val author: String? = null,
    val status: String? = null,
    val progress: LibraryReadingProgressDto? = null,
)

@Serializable
internal data class LibraryReadingProgressDto(
    @SerialName("read_at") val readAt: Instant? = null,
)
