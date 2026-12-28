package read.book.bookie.shared.data.reader

import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.domain.reader.SavedPosition

/**
 * 테마와 보기 설정은 기기 단위로, 마지막 읽은 위치와 책갈피는 로그인 계정별로 저장한다.
 *
 * [Settings] 는 Android 에서는 SharedPreferences, iOS 에서는 NSUserDefaults 를 쓴다.
 * 좋아요·메모는 원본과 같이 메모리에만 둔다.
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

    override fun loadBookmarks(bookId: String): List<SavedPosition> {
        val raw = settings.getStringOrNull(bookmarksKey(bookId)) ?: return emptyList()
        return try {
            Json.decodeFromString(BookmarkListSerializer, raw).map { SavedPosition(it.paragraph, it.offset) }
        } catch (_: SerializationException) {
            // 형식이 바뀌었거나 깨졌으면 책갈피 없이 시작한다. 읽기를 막지 않는다.
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    override fun saveBookmarks(bookId: String, value: List<SavedPosition>) {
        if (value.isEmpty()) {
            settings.remove(bookmarksKey(bookId))
            return
        }
        val stored = value.map { StoredBookmark(it.paragraphId, it.offset) }
        settings.putString(bookmarksKey(bookId), Json.encodeToString(BookmarkListSerializer, stored))
    }

    private fun bookmarksKey(bookId: String) = "$readerKeyPrefix.bookmarks.$bookId"

    private fun paragraphKey(bookId: String) = "$readerKeyPrefix.position.$bookId.paragraph"

    private fun offsetKey(bookId: String) = "$readerKeyPrefix.position.$bookId.offset"

    @Serializable
    private data class StoredBookmark(val paragraph: String, val offset: Int)

    private companion object {
        val BookmarkListSerializer = ListSerializer(StoredBookmark.serializer())
        const val KEY_DARK = "reader.dark"
        const val KEY_FONT_SCALE = "reader.fontScale"
        const val KEY_LINE_HEIGHT = "reader.lineHeight"
        const val KEY_SCROLL = "reader.scroll"
    }
}
