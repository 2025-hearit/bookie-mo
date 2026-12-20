package read.book.bookie.shared.data.book

import read.book.bookie.shared.data.network.BookieJson
import read.book.bookie.shared.data.network.mapDataErrors
import read.book.bookie.shared.domain.book.Book
import read.book.bookie.shared.domain.book.BookCharacter
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.book.Chapter
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

/** 서버에서 책을 받고 [BookCache] 에 둔다. 서버에 닿지 않으면 저장해 둔 책을 준다. 실패는 모두 DataError 로 던진다. */
internal class DefaultBookRepository(
    private val api: BookApi,
    private val cache: BookCache,
    private val dispatcher: CoroutineDispatcher,
) : BookRepository {
    override suspend fun openBook(bookId: String): Book =
        mapDataErrors {
            withContext(dispatcher) {
                try {
                    fetch(bookId)
                } catch (e: IOException) {
                    cached(bookId) ?: throw e
                } catch (e: ServerResponseException) {
                    cached(bookId) ?: throw e
                }
            }
        }

    override suspend fun currentParagraph(bookId: String): String? = mapDataErrors { api.progress(bookId)?.current }

    override suspend fun saveProgress(
        bookId: String,
        current: String,
        furthest: String,
    ) = mapDataErrors {
        // 서버는 보낸 문단을 current 로 두고 더 멀면 furthest 도 옮긴다. 그래서 먼 곳을 먼저 보낸다.
        if (furthest != current) api.putProgress(bookId, furthest)
        api.putProgress(bookId, current)
    }

    override suspend fun characters(
        bookId: String,
        sentenceId: String,
    ): List<BookCharacter> = mapDataErrors { api.characters(bookId, sentenceId).characters.map { it.toDomain() } }

    private suspend fun fetch(bookId: String): Book {
        val book = api.book(bookId)
        return try {
            download(book)
        } catch (e: ClientRequestException) {
            // 장 파일의 서명 URL 이 만료되면 403(GCS). 목록을 다시 받아 한 번만 더 해 본다.
            if (e.response.status != HttpStatusCode.Forbidden) throw e
            download(api.book(bookId))
        }
    }

    private suspend fun download(book: BookDto): Book {
        val chapters =
            coroutineScope {
                book.chapters
                    .filter { !it.locked }
                    .map { info -> async { chapter(book.book, info) } }
                    .awaitAll()
            }
        bestEffort { cache.writeBook(book) }
        return book.toDomain(chapters)
    }

    private suspend fun chapter(
        bookId: String,
        info: ChapterInfoDto,
    ): Chapter {
        cache.readChapter(bookId, info)?.let { return parse(it) }
        val bytes = api.chapterFile(checkNotNull(info.url) { "${info.chapter}장의 주소가 없습니다" })
        check(bytes.matches(info)) { "${info.chapter}장 파일이 깨졌습니다" }
        val chapter = parse(bytes)
        bestEffort { cache.writeChapter(bookId, info, bytes) }
        return chapter
    }

    private fun cached(bookId: String): Book? {
        val book = cache.readBook(bookId) ?: return null
        val chapters = book.chapters.filter { !it.locked }.mapNotNull { cache.readChapter(bookId, it)?.let(::parse) }
        return if (chapters.isEmpty()) null else book.toDomain(chapters)
    }

    /** 캐시는 다음 실행을 빠르게 할 뿐이다. 디스크가 가득 차는 등 쓰기에 실패해도 이미 받은 책은 연다. */
    private inline fun bestEffort(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 다음에 다시 받는다.
        }
    }

    private fun parse(bytes: ByteArray): Chapter = BookieJson.decodeFromString<ChapterDto>(bytes.decodeToString()).toDomain()

    private fun BookDto.toDomain(chapters: List<Chapter>) =
        Book(id = book, rev = rev, title = title, author = author, chapters = chapters)
}
