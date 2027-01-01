package read.book.bookie.mocknetwork

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString.Companion.encodeUtf8

internal const val DEMIAN_BOOK_PATH = "/v1/books/demian"
internal const val DEMIAN_CHAPTER_PATH = "/mock/books/demian/chapter-1.json"
internal const val DEMIAN_PROGRESS_PATH = "$DEMIAN_BOOK_PATH/progress"
internal const val DEMIAN_ANNOTATIONS_PATH = "$DEMIAN_BOOK_PATH/annotations"

internal val mockDemianApiPaths = setOf(DEMIAN_BOOK_PATH, DEMIAN_PROGRESS_PATH, DEMIAN_ANNOTATIONS_PATH)

internal val mockDemianChapter =
    Json.parseToJsonElement(
        """
        {
          "schema": "chapter/v1",
          "chapter": 1,
          "title": "데미안 미리보기",
          "rev": "mock-reader-1",
          "paragraphs": [
            {
              "id": "c1-p001",
              "sentences": [
                {"id": "c1-p001-s1", "ko": "도서관 창가에 앉아 노트를 펼쳤다."},
                {"id": "c1-p001-s2", "ko": "오늘은 마음에 남는 문장을 천천히 읽기로 했다."}
              ]
            },
            {
              "id": "c1-p002",
              "sentences": [
                {"id": "c1-p002-s1", "ko": "책장을 넘기자 창밖에서 바람 소리가 들렸다."},
                {"id": "c1-p002-s2", "ko": "잠시 읽던 곳을 표시해 두고 고개를 들었다."}
              ]
            }
          ]
        }
        """.trimIndent(),
    )

internal val mockDemianParagraphIds =
    mockDemianChapter.jsonObject
        .getValue("paragraphs")
        .jsonArray
        .map { paragraph ->
            paragraph.jsonObject
                .getValue("id")
                .jsonPrimitive
                .content
        }.toSet()

private val mockDemianChapterHash =
    mockDemianChapter
        .toString()
        .encodeUtf8()
        .sha256()
        .hex()

internal val mockDemianBook =
    Json.parseToJsonElement(
        """
        {
          "book": "demian",
          "title": "데미안",
          "author": "헤르만 헤세",
          "rev": "mock-reader-1",
          "chapters": [
            {
              "chapter": 1,
              "id": "c1",
              "rev": "mock-reader-1",
              "sha256": "$mockDemianChapterHash",
              "locked": false,
              "url": "https://files.bookie.test$DEMIAN_CHAPTER_PATH"
            }
          ]
        }
        """.trimIndent(),
    )
