package com.bookie.app.data.book

import com.bookie.app.data.network.BookieJson
import com.bookie.app.domain.book.Book
import com.bookie.app.domain.book.BookCharacter
import com.bookie.app.domain.book.BookRepository
import com.bookie.app.domain.book.Chapter
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

internal class RemoteBookRepository(
    private val api: BookApi,
    private val cache: BookCache,
    private val dispatcher: CoroutineDispatcher,
) : BookRepository {
    override suspend fun openBook(bookId: String): Book =
        withContext(dispatcher) {
            try {
                fetch(bookId)
            } catch (e: IOException) {
                cached(bookId) ?: throw e
            } catch (e: ServerResponseException) {
                cached(bookId) ?: throw e
            }
        }

    override suspend fun currentParagraph(bookId: String): String? = api.progress(bookId)?.current

    override suspend fun saveProgress(
        bookId: String,
        current: String,
        furthest: String,
    ) {
        // 서버는 보낸 문단을 current 로 두고 더 멀면 furthest 도 옮긴다. 그래서 먼 곳을 먼저 보낸다.
        if (furthest != current) api.putProgress(bookId, furthest)
        api.putProgress(bookId, current)
    }

    override suspend fun characters(
        bookId: String,
        sentenceId: String,
    ): List<BookCharacter> = api.characters(bookId, sentenceId).characters.map { it.toDomain() }

    private suspend fun fetch(bookId: String): Book =
        try {
            download(api.book(bookId))
        } catch (e: ClientRequestException) {
            // 서명 URL 이 만료되면 403(GCS). 목록을 다시 받아 한 번만 더 해 본다.
            val expiredUrl = e.response.status == HttpStatusCode.Forbidden
            if (expiredUrl) download(api.book(bookId)) else throw e
        }

    private suspend fun download(book: BookDto): Book {
        val chapters =
            coroutineScope {
                book.chapters
                    .filter { !it.locked }
                    .map { info -> async { chapter(book.book, info) } }
                    .awaitAll()
            }
        cache.writeBook(book)
        return book.toDomain(chapters)
    }

    private suspend fun chapter(
        bookId: String,
        info: ChapterInfoDto,
    ): Chapter {
        cache.readChapter(bookId, info)?.let { return parse(it) }
        val bytes = api.chapterFile(checkNotNull(info.url) { "${info.chapter}장의 주소가 없습니다" })
        check(bytes.matches(info)) { "${info.chapter}장 파일이 깨졌습니다. 다시 시도해 주세요" }
        val chapter = parse(bytes)
        cache.writeChapter(bookId, info, bytes)
        return chapter
    }

    private fun cached(bookId: String): Book? {
        val book = cache.readBook(bookId) ?: return null
        val chapters = book.chapters.filter { !it.locked }.mapNotNull { cache.readChapter(bookId, it)?.let(::parse) }
        return if (chapters.isEmpty()) null else book.toDomain(chapters)
    }

    private fun parse(bytes: ByteArray): Chapter = BookieJson.decodeFromString<ChapterDto>(bytes.decodeToString()).toDomain()

    private fun BookDto.toDomain(chapters: List<Chapter>) =
        Book(id = book, rev = rev, title = title, author = author, chapters = chapters)
}
