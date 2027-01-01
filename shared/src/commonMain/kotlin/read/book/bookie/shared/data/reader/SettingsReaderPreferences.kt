package read.book.bookie.shared.data.reader

import com.russhwolf.settings.Settings
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.domain.reader.SavedAnnotation
import read.book.bookie.shared.domain.reader.SavedPosition

/**
 * 테마와 보기 설정은 기기 단위로, 읽은 위치·책갈피·좋아요·메모는 계정별로 저장한다.
 *
 * [Settings] 는 Android 에서는 SharedPreferences, iOS 에서는 NSUserDefaults 를 쓴다.
 */
internal class SettingsReaderPreferences(
    private val settings: Settings,
    accountId: String? = null,
) : ReaderPreferences {
    private val readerKeyPrefix = accountId?.let { "reader.account.$it" } ?: "reader"

    override fun loadSettings(): ReaderSettings {
        val default = ReaderSettings()
        return ReaderSettings(
            dark = settings.getBoolean(KEY_DARK, default.dark),
            fontScale = settings.getFloat(KEY_FONT_SCALE, default.fontScale),
            lineHeight = settings.getFloat(KEY_LINE_HEIGHT, default.lineHeight),
            scroll = settings.getBoolean(KEY_SCROLL, default.scroll),
        )
    }

    override fun saveSettings(value: ReaderSettings) {
        settings.putBoolean(KEY_DARK, value.dark)
        settings.putFloat(KEY_FONT_SCALE, value.fontScale)
        settings.putFloat(KEY_LINE_HEIGHT, value.lineHeight)
        settings.putBoolean(KEY_SCROLL, value.scroll)
    }

    override fun loadPosition(bookId: String): SavedPosition? {
        val paragraphId = settings.getStringOrNull(paragraphKey(bookId)) ?: return null
        return SavedPosition(paragraphId, settings.getInt(offsetKey(bookId), 0))
    }

    override fun savePosition(
        bookId: String,
        value: SavedPosition,
    ) {
        settings.putString(paragraphKey(bookId), value.paragraphId)
        settings.putInt(offsetKey(bookId), value.offset)
    }

    override fun loadBookmarks(bookId: String): List<SavedPosition> =
        readList(bookmarksKey(bookId), BookmarkListSerializer).map { SavedPosition(it.paragraph, it.offset) }

    override fun saveBookmarks(bookId: String, value: List<SavedPosition>) =
        writeList(bookmarksKey(bookId), BookmarkListSerializer, value.map { StoredBookmark(it.paragraphId, it.offset) })

    override fun loadAnnotations(bookId: String): List<SavedAnnotation> =
        // 문장 id 가 없는 값은 문단 단위였던 개발 중 형식이라 버린다.
        readList(annotationsKey(bookId), AnnotationListSerializer).mapNotNull {
            SavedAnnotation(it.id, it.paragraph, it.sentence ?: return@mapNotNull null, it.text, it.liked, it.memo)
        }

    override fun saveAnnotations(bookId: String, value: List<SavedAnnotation>) =
        writeList(
            annotationsKey(bookId),
            AnnotationListSerializer,
            value.map { StoredAnnotation(it.id, it.paragraphId, it.sentenceId, it.text, it.liked, it.memo) },
        )

    /** 형식이 바뀌었거나 깨졌으면 빈 목록으로 시작한다. 읽기를 막지 않는다. */
    private fun <T> readList(key: String, serializer: KSerializer<List<T>>): List<T> {
        val raw = settings.getStringOrNull(key) ?: return emptyList()
        return try {
            Json.decodeFromString(serializer, raw)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun <T> writeList(key: String, serializer: KSerializer<List<T>>, value: List<T>) {
        if (value.isEmpty()) settings.remove(key) else settings.putString(key, Json.encodeToString(serializer, value))
    }

    private fun bookmarksKey(bookId: String) = "$readerKeyPrefix.bookmarks.$bookId"

    private fun annotationsKey(bookId: String) = "$readerKeyPrefix.annotations.$bookId"

    private fun paragraphKey(bookId: String) = "$readerKeyPrefix.position.$bookId.paragraph"

    private fun offsetKey(bookId: String) = "$readerKeyPrefix.position.$bookId.offset"

    @Serializable
    private data class StoredBookmark(val paragraph: String, val offset: Int)

    @Serializable
    private data class StoredAnnotation(
        val id: String,
        val paragraph: String,
        val sentence: String? = null,
        val text: String,
        val liked: Boolean = false,
        val memo: String? = null,
    )

    private companion object {
        val BookmarkListSerializer = ListSerializer(StoredBookmark.serializer())
        val AnnotationListSerializer = ListSerializer(StoredAnnotation.serializer())
        const val KEY_DARK = "reader.dark"
        const val KEY_FONT_SCALE = "reader.fontScale"
        const val KEY_LINE_HEIGHT = "reader.lineHeight"
        const val KEY_SCROLL = "reader.scroll"
    }
}
