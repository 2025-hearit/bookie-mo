package read.book.bookie.shared.data.reader

import read.book.bookie.shared.data.network.mapDataErrors
import read.book.bookie.shared.domain.reader.AnnotationRepository
import read.book.bookie.shared.domain.reader.RemoteAnnotation
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** @param client 토큰을 붙이는 클라이언트 */
internal class RemoteAnnotationRepository(
    private val client: HttpClient,
) : AnnotationRepository {
    override suspend fun annotations(bookId: String): List<RemoteAnnotation> =
        mapDataErrors {
            client.get("v1/books/$bookId/annotations").body<AnnotationListDto>().annotations.mapNotNull { it.toDomain() }
        }

    // 좋아요는 문장 단위라 글자 위치를 0 으로 보낸다.
    override suspend fun like(
        bookId: String,
        sentenceId: String,
        text: String,
    ): String = create(bookId, AnnotationCreateRequest(KIND_LIKE, rangeOf(sentenceId, 0), quote = text.take(MAX_TEXT)))

    override suspend fun createMemo(
        bookId: String,
        sentenceId: String,
        text: String,
        memo: String,
    ): String =
        create(
            bookId,
            AnnotationCreateRequest(KIND_NOTE, rangeOf(sentenceId, text.length), quote = text.take(MAX_TEXT), note = memo.take(MAX_TEXT)),
        )

    override suspend fun updateMemo(
        id: String,
        memo: String,
    ) = mapDataErrors {
        client.patch("v1/annotations/$id") {
            contentType(ContentType.Application.Json)
            setBody(AnnotationPatchRequest(note = memo.take(MAX_TEXT)))
        }
        Unit
    }

    override suspend fun delete(id: String) =
        mapDataErrors {
            client.delete("v1/annotations/$id")
            Unit
        }

    private suspend fun create(
        bookId: String,
        request: AnnotationCreateRequest,
    ): String =
        mapDataErrors {
            client
                .post("v1/books/$bookId/annotations") {
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }.body<AnnotationDto>()
                .id
        }

    /** 문장 하나 전체: 처음부터 [end](문장 길이, 끝은 포함하지 않음)까지 */
    private fun rangeOf(
        sentenceId: String,
        end: Int,
    ) = AnnotationRangeDto(AnnotationPointDto(sentenceId, 0), AnnotationPointDto(sentenceId, end))

    private companion object {
        const val KIND_LIKE = "like"
        const val KIND_NOTE = "note"

        /** 서버가 받는 인용·메모 글 최대 길이 */
        const val MAX_TEXT = 2000
    }
}

// bookie-backend `contracts/openapi-app.yaml` 의 형식. 앱이 쓰는 필드만 적는다.

@Serializable
internal data class AnnotationListDto(val annotations: List<AnnotationDto>)

@Serializable
internal data class AnnotationDto(
    val id: String,
    val kind: String,
    val range: AnnotationRangeDto,
    val note: String? = null,
) {
    fun toDomain(): RemoteAnnotation? =
        when (kind) {
            "like" -> RemoteAnnotation(id, range.start.sentenceId, memo = null)
            "note" -> note?.takeIf { it.isNotBlank() }?.let { RemoteAnnotation(id, range.start.sentenceId, memo = it) }
            else -> null
        }
}

@Serializable
internal data class AnnotationRangeDto(
    val start: AnnotationPointDto,
    val end: AnnotationPointDto,
)

@Serializable
internal data class AnnotationPointDto(
    @SerialName("sentence_id") val sentenceId: String,
    val offset: Int,
)

@Serializable
internal data class AnnotationCreateRequest(
    val kind: String,
    val range: AnnotationRangeDto,
    val quote: String? = null,
    val note: String? = null,
)

@Serializable
internal data class AnnotationPatchRequest(val note: String)
