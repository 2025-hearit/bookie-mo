package read.book.bookie.shared.data.book

import read.book.bookie.shared.data.network.BookieJson
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/** 받은 책을 앱 캐시 폴더에 둔다. 장 파일은 이름에 rev 가 들어가 판이 바뀌면 다른 파일이 된다. */
internal class BookCache(
    private val fileSystem: FileSystem,
    private val root: Path,
) {
    fun readBook(bookId: String): BookDto? = read(indexPath(bookId))?.let { runCatching { BookieJson.decodeFromString<BookDto>(it.decodeToString()) }.getOrNull() }

    /** 모든 장을 받은 뒤에 부른다. 지금 판에 없는 장 파일은 지운다. 금방 만료되는 URL 은 저장하지 않는다. */
    fun writeBook(book: BookDto) {
        val stored = book.copy(chapters = book.chapters.map { it.copy(url = null) })
        write(indexPath(book.book), BookieJson.encodeToString(stored).encodeToByteArray())
        val keep = book.chapters.map { chapterPath(book.book, it) }.toSet()
        fileSystem
            .listOrNull(chaptersDir(book.book))
            .orEmpty()
            .filter { it !in keep }
            .forEach { fileSystem.delete(it, mustExist = false) }
    }

    /** 저장된 파일이 없거나 깨졌으면 null */
    fun readChapter(
        bookId: String,
        chapter: ChapterInfoDto,
    ): ByteArray? = read(chapterPath(bookId, chapter))?.takeIf { it.matches(chapter) }

    fun writeChapter(
        bookId: String,
        chapter: ChapterInfoDto,
        bytes: ByteArray,
    ) = write(chapterPath(bookId, chapter), bytes)

    private fun bookDir(bookId: String) = root / "books".toPath() / bookId

    private fun indexPath(bookId: String) = bookDir(bookId) / "book.json"

    private fun chaptersDir(bookId: String) = bookDir(bookId) / "chapters"

    private fun chapterPath(
        bookId: String,
        chapter: ChapterInfoDto,
    ) = chaptersDir(bookId) / "${chapter.id}.${chapter.rev}.json"

    private fun read(path: Path): ByteArray? =
        if (fileSystem.exists(path)) fileSystem.read(path) { readByteArray() } else null

    /** 쓰다가 앱이 꺼져도 반쪽 파일이 남지 않게 임시 파일에 쓰고 옮긴다. */
    private fun write(
        path: Path,
        bytes: ByteArray,
    ) {
        val parent = checkNotNull(path.parent)
        fileSystem.createDirectories(parent)
        val temp = parent / "${path.name}.tmp"
        fileSystem.write(temp) { write(bytes) }
        fileSystem.atomicMove(temp, path)
    }
}

internal fun ByteArray.matches(chapter: ChapterInfoDto): Boolean = toByteString().sha256().hex() == chapter.sha256
