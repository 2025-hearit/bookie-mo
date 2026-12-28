package read.book.bookie.shared.data.book

import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import okio.ByteString.Companion.encodeUtf8
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import read.book.bookie.shared.data.auth.AuthApi
import read.book.bookie.shared.data.auth.AuthSession
import read.book.bookie.shared.data.auth.BackendDevelopmentSignIn
import read.book.bookie.shared.data.auth.SettingsTokenStore
import read.book.bookie.shared.data.network.ApiConfig
import read.book.bookie.shared.data.network.apiHttpClient
import read.book.bookie.shared.data.network.plainHttpClient
import read.book.bookie.shared.domain.book.Book
import read.book.bookie.shared.domain.common.DataError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultBookRepositoryTest {
    /** 로그인, 책, 장 파일을 흉내 내는 서버 */
    private class FakeServer {
        val requests = mutableListOf<String>()
        val fileAuthorization = mutableListOf<String?>()
        var offline = false
        var rejectedAccess: String? = null
        var rejectRefresh = false
        var expiredUrls = 0
        var corrupted = false
        var lockedChapter: Int? = null
        var bookStatus: HttpStatusCode? = null
        var chapters = mutableMapOf(1 to chapter(1, "a"), 2 to chapter(2, "a"))
        private var tokenCount = 0

        suspend fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
            if (offline) throw IOException("offline")
            val path = request.url.encodedPath
            val auth = request.headers[HttpHeaders.Authorization]
            requests += "${request.method.value} $path"
            if (request.url.host == "files.test") {
                fileAuthorization += auth
                if (expiredUrls > 0) {
                    expiredUrls--
                    return respond("", HttpStatusCode.Forbidden)
                }
                val body = chapters.getValue(path.removePrefix("/").toInt())
                return respond(if (corrupted) "$body " else body)
            }
            return when {
                path == "/v1/auth/dev" -> {
                    json(newTokens())
                }

                path == "/v1/auth/refresh" -> {
                    if (rejectRefresh) {
                        respond(
                            "",
                            HttpStatusCode.Unauthorized,
                        )
                    } else {
                        json(newTokens())
                    }
                }

                auth == null || auth == rejectedAccess -> {
                    respond("", HttpStatusCode.Unauthorized)
                }

                path.endsWith("/progress") && request.method == HttpMethod.Put -> {
                    requests[requests.lastIndex] += " " +
                        request.body
                            .toByteArray()
                            .decodeToString()
                    json("{}")
                }

                path.endsWith("/progress") -> {
                    respond("", HttpStatusCode.NotFound)
                }

                path.endsWith("/characters") -> {
                    json("""{"characters":[{"id":"mina","name":"미나","in_scene":true,"card":"."}]}""")
                }

                bookStatus != null -> {
                    respond("", bookStatus!!)
                }

                else -> {
                    json(book())
                }
            }
        }

        private fun newTokens(): String {
            tokenCount++
            return """{"access_token":"access$tokenCount","refresh_token":"refresh$tokenCount","expires_in":1800}"""
        }

        private fun book(): String {
            val list =
                chapters.entries.joinToString(",") { (n, body) ->
                    val locked = n == lockedChapter
                    val url = if (locked) "null" else "\"https://files.test/$n?sig=x\""
                    """{"chapter":$n,"id":"c$n","title":"$n","rev":"${rev(body)}","chars":1,"free":true,
                        "locked":$locked,"url":$url,"sha256":"${
                        body.encodeUtf8().sha256().hex()
                    }"}"""
                }
            return """{"book":"tale","title":"이야기","author":null,"owned":true,"rev":"r1","credit":{},"chapters":[$list]}"""
        }

        private fun MockRequestHandleScope.json(body: String) =
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
    }

    // 가짜 서버와 FakeFileSystem 은 스레드 안전하지 않으므로 한 번에 하나씩 돌린다.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dispatcher = Dispatchers.Default.limitedParallelism(1)
    private val server = FakeServer()
    private val settings = MapSettings()
    private val fileSystem = FakeFileSystem()
    private val repository = newRepository()

    private fun newRepository(): DefaultBookRepository {
        val engine =
            MockEngine(
                MockEngineConfig().apply {
                    dispatcher = this@DefaultBookRepositoryTest.dispatcher
                    addHandler { request -> with(server) { handle(request) } }
                },
            )
        val config = ApiConfig(baseUrl = "https://api.test/", devUserName = "dev")
        val plain = plainHttpClient(config, engine)
        val authApi = AuthApi(plain)
        val session =
            AuthSession(
                authApi,
                BackendDevelopmentSignIn(authApi, config),
                SettingsTokenStore(settings),
            )
        return DefaultBookRepository(
            api = BookApi(apiHttpClient(config, session, engine), plain),
            cache = BookCache(fileSystem, "/cache".toPath()),
            dispatcher = dispatcher,
        )
    }

    private fun fileRequests() = server.requests.filter { it.matches(Regex("GET /\\d+")) }

    private fun Book.firstSentences() =
        chapters.map {
            it.paragraphs
                .first()
                .sentences
                .first()
                .text
        }

    @Test
    fun `로그인한 뒤 책과 장을 받는다`() =
        runTest {
            val book = repository.openBook("tale")
            assertEquals("POST /v1/auth/dev", server.requests.first())
            assertEquals(listOf("1장 a", "2장 a"), book.firstSentences())
            assertNull(book.author)
        }

    @Test
    fun `장 파일 서버에는 토큰을 보내지 않는다`() =
        runTest {
            repository.openBook("tale")
            assertEquals(listOf(null, null), server.fileAuthorization.toList<String?>())
        }

    @Test
    fun `rev가 바뀐 장만 다시 받는다`() =
        runTest {
            repository.openBook("tale")
            server.requests.clear()
            server.chapters[2] = chapter(2, "b")
            assertEquals(listOf("1장 a", "2장 b"), repository.openBook("tale").firstSentences())
            assertEquals(listOf("GET /2"), fileRequests())
            assertEquals(2, fileSystem.list("/cache/books/tale/chapters".toPath()).size, "옛 장 파일은 지운다")
        }

    @Test
    fun `저장된 장이 깨졌으면 다시 받는다`() =
        runTest {
            repository.openBook("tale")
            val file =
                fileSystem
                    .list("/cache/books/tale/chapters".toPath())
                    .first { it.name.startsWith("c1.") }
            fileSystem.write(file) { writeUtf8("깨짐") }
            server.requests.clear()
            repository.openBook("tale")
            assertEquals(listOf("GET /1"), fileRequests())
        }

    @Test
    fun `sha256이 다르면 저장하지 않고 실패한다`() =
        runTest {
            server.corrupted = true
            assertFailsWith<DataError.InvalidData> { repository.openBook("tale") }
            assertNull(fileSystem.listOrNull("/cache/books/tale/chapters".toPath()))
        }

    @Test
    fun `오프라인이면 저장해 둔 책을 준다`() =
        runTest {
            repository.openBook("tale")
            server.offline = true
            assertEquals(listOf("1장 a", "2장 a"), newRepository().openBook("tale").firstSentences())
        }

    @Test
    fun `오프라인이고 저장해 둔 책도 없으면 실패한다`() =
        runTest {
            server.offline = true
            assertFailsWith<DataError.Network> { repository.openBook("tale") }
        }

    @Test
    fun `저장한 목록에 서명 URL이 남지 않는다`() =
        runTest {
            repository.openBook("tale")
            val index = fileSystem.read("/cache/books/tale/book.json".toPath()) { readUtf8() }
            assertTrue("files.test" !in index)
        }

    @Test
    fun `서명 URL이 만료되면 목록을 다시 받는다`() =
        runTest {
            server.expiredUrls = 1
            assertEquals(listOf("1장 a", "2장 a"), repository.openBook("tale").firstSentences())
            assertEquals(2, server.requests.count { it == "GET /v1/books/tale" })
        }

    @Test
    fun `목록 요청이 403이면 다시 받지 않고 Http 오류로 실패한다`() =
        runTest {
            server.bookStatus = HttpStatusCode.Forbidden
            val error = assertFailsWith<DataError.Http> { repository.openBook("tale") }
            assertEquals(403, error.status)
            assertEquals(1, server.requests.count { it == "GET /v1/books/tale" })
        }

    @Test
    fun `서버 오류이고 저장해 둔 책도 없으면 Http 오류로 실패한다`() =
        runTest {
            server.bookStatus = HttpStatusCode.InternalServerError
            assertEquals(500, assertFailsWith<DataError.Http> { repository.openBook("tale") }.status)
        }

    @Test
    fun `서버 오류여도 저장해 둔 책이 있으면 준다`() =
        runTest {
            repository.openBook("tale")
            server.bookStatus = HttpStatusCode.ServiceUnavailable
            assertEquals(listOf("1장 a", "2장 a"), newRepository().openBook("tale").firstSentences())
        }

    @Test
    fun `잠긴 장은 받지 않는다`() =
        runTest {
            server.lockedChapter = 2
            assertEquals(listOf("1장 a"), repository.openBook("tale").firstSentences())
        }

    @Test
    fun `access token이 만료되면 갱신하고 저장한다`() =
        runTest {
            repository.openBook("tale")
            server.rejectedAccess = "Bearer access1"
            newRepository().openBook("tale")
            assertEquals(1, server.requests.count { it == "POST /v1/auth/refresh" })
            assertEquals("refresh2", settings.getStringOrNull("auth.refreshToken"))
        }

    @Test
    fun `갱신이 거절되면 다시 로그인한다`() =
        runTest {
            repository.openBook("tale")
            server.rejectedAccess = "Bearer access1"
            server.rejectRefresh = true
            assertNotNull(newRepository().openBook("tale"))
            assertEquals(2, server.requests.count { it == "POST /v1/auth/dev" })
        }

    @Test
    fun `읽은 곳은 먼 문단을 먼저 올리고 지금 문단을 나중에 올린다`() =
        runTest {
            repository.saveProgress("tale", current = "c1-p001", furthest = "c1-p003")
            assertEquals(
                listOf(
                    "c1-p003",
                    "c1-p001",
                ).map { """PUT /v1/books/tale/progress {"paragraph_id":"$it"}""" },
                server.requests.filter { it.startsWith("PUT") },
            )
        }

    @Test
    fun `읽은 기록이 없으면 null이고 인물은 장면 표시와 함께 준다`() =
        runTest {
            assertNull(repository.currentParagraph("tale"))
            val character = repository.characters("tale", "c1-p001-s1").single()
            assertEquals("미나" to true, character.name to character.inScene)
        }
}

private fun rev(body: String) =
    body
        .encodeUtf8()
        .sha256()
        .hex()
        .take(12)

private fun chapter(
    number: Int,
    version: String,
) = """{"schema":"chapter/v1","book":"tale","chapter":$number,"title":"$number","rev":"000000000000","credit":{},
    "paragraphs":[{"id":"c$number-p001","sentences":[
      {"id":"c$number-p001-s1","ko":"${number}장 $version","status":"ai","alts":[{"id":"x","ko":"y"}],"notes":[]}]}]}"""
