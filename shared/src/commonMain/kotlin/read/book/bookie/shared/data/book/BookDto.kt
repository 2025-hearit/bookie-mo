package read.book.bookie.shared.data.book

import read.book.bookie.shared.domain.book.BookCharacter
import read.book.bookie.shared.domain.book.Chapter
import read.book.bookie.shared.domain.book.Paragraph
import read.book.bookie.shared.domain.book.Sentence
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// bookie-backend `contracts/` 의 형식. 앱이 쓰는 필드만 적는다.

/** `GET /v1/books/{book}` */
@Serializable
internal data class BookDto(
    val book: String,
    val title: String,
    val author: String? = null,
    val rev: String,
    val chapters: List<ChapterInfoDto>,
)

@Serializable
internal data class ChapterInfoDto(
    val chapter: Int,
    val id: String,
    val rev: String,
    val sha256: String,
    val locked: Boolean,
    /** 짧게 유효한 서명 URL. 잠긴 장이면 null */
    val url: String? = null,
)

/** 장 파일 (chapter/v1) */
@Serializable
internal data class ChapterDto(
    val schema: String,
    val chapter: Int,
    val title: String,
    val rev: String,
    val paragraphs: List<ParagraphDto>,
) {
    fun toDomain(): Chapter {
        require(schema == SCHEMA) { "읽을 수 없는 장 형식입니다: $schema (필요: $SCHEMA)" }
        return Chapter(number = chapter, title = title, rev = rev, paragraphs = paragraphs.map { it.toDomain() })
    }

    companion object {
        const val SCHEMA = "chapter/v1"
    }
}

@Serializable
internal data class ParagraphDto(
    val id: String,
    val kind: String = "text",
    @SerialName("section_break_before") val sectionBreakBefore: Boolean = false,
    val sentences: List<SentenceDto>,
) {
    fun toDomain() =
        Paragraph(
            id = id,
            sentences = sentences.map { Sentence(it.id, it.ko) },
            epigraph = kind == "epigraph",
            sectionBreakBefore = sectionBreakBefore,
        )
}

@Serializable
internal data class SentenceDto(val id: String, val ko: String)

/** `PUT /v1/books/{book}/progress` */
@Serializable
internal data class PositionRequest(
    @SerialName("paragraph_id") val paragraphId: String,
)

@Serializable
internal data class ProgressDto(val current: String)

/** `GET /v1/books/{book}/characters` */
@Serializable
internal data class CharacterListDto(val characters: List<CharacterDto>)

@Serializable
internal data class CharacterDto(
    val id: String,
    val name: String,
    @SerialName("in_scene") val inScene: Boolean = false,
) {
    fun toDomain() = BookCharacter(id, name, inScene)
}
