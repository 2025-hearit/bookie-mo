package read.book.bookie.shared.data.reader

import read.book.bookie.shared.data.network.ApiConfig
import read.book.bookie.shared.data.network.plainHttpClient
import read.book.bookie.shared.domain.reader.RemoteAnnotation
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteAnnotationRepositoryTest {
    private val requests = mutableListOf<String>()
    private var response = """{"id":"an_1","book":"tale","kind":"like","chapter":1,"chapter_rev":"r",
        "range":{"start":{"sentence_id":"c1-p001-s1","offset":0},"end":{"sentence_id":"c1-p001-s1","offset":0}}}"""

    private val repository =
        RemoteAnnotationRepository(
            plainHttpClient(
                ApiConfig(baseUrl = "https://api.test/", devUserName = "dev"),
                MockEngine { request ->
                    requests += "${request.method.value} ${request.url.encodedPath} " + request.body.toByteArray().decodeToString()
                    respond(response, headers = headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ),
        )

    @Test
    fun `좋아요는 문장 하나를 글자 위치 0 으로 보낸다`() = runTest {
        assertEquals("an_1", repository.like("tale", "c1-p001-s1", "하나."))
        assertEquals(
            """POST /v1/books/tale/annotations {"kind":"like","range":{"start":{"sentence_id":"c1-p001-s1","offset":0},"end":{"sentence_id":"c1-p001-s1","offset":0}},"quote":"하나."}""",
            requests.single(),
        )
    }

    @Test
    fun `메모는 문장 전체를 인용과 함께 보낸다`() = runTest {
        repository.createMemo("tale", "c1-p001-s1", "하나.", "생각")
        assertEquals(
            """POST /v1/books/tale/annotations {"kind":"note","range":{"start":{"sentence_id":"c1-p001-s1","offset":0},"end":{"sentence_id":"c1-p001-s1","offset":3}},"quote":"하나.","note":"생각"}""",
            requests.single(),
        )
    }

    @Test
    fun `메모 고치기와 지우기는 annotation id 로 부른다`() = runTest {
        repository.updateMemo("an_1", "다른 생각")
        repository.delete("an_1")
        assertEquals(listOf("""PATCH /v1/annotations/an_1 {"note":"다른 생각"}""", "DELETE /v1/annotations/an_1 "), requests)
    }

    @Test
    fun `목록에서 좋아요와 메모만 받고 색만 칠한 하이라이트는 뺀다`() = runTest {
        fun item(id: String, kind: String, note: String?) =
            """{"id":"$id","book":"tale","kind":"$kind","chapter":1,"chapter_rev":"r","note":${note?.let { "\"$it\"" } ?: "null"},
                "range":{"start":{"sentence_id":"c1-p00$id-s1","offset":0},"end":{"sentence_id":"c1-p00$id-s1","offset":2}}}"""
        response = """{"annotations":[${item("1", "like", null)},${item("2", "note", "생각")},${item("3", "highlight", null)}]}"""
        assertEquals(
            listOf(RemoteAnnotation("1", "c1-p001-s1", null), RemoteAnnotation("2", "c1-p002-s1", "생각")),
            repository.annotations("tale"),
        )
    }
}
