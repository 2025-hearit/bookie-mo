package read.book.bookie.shared.data.reader

import com.russhwolf.settings.Settings
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.domain.reader.SavedPosition

/**
 * 테마와 보기 설정, 마지막 읽은 위치를 저장한다.
 *
 * [Settings] 는 Android 에서는 SharedPreferences, iOS 에서는 NSUserDefaults 를 쓴다.
 * 좋아요·메모는 원본과 같이 메모리에만 둔다.
 */
internal class SettingsReaderPreferences(
    private val settings: Settings,
) : ReaderPreferences {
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

    private fun paragraphKey(bookId: String) = "reader.position.$bookId.paragraph"

    private fun offsetKey(bookId: String) = "reader.position.$bookId.offset"

    private companion object {
        const val KEY_DARK = "reader.dark"
        const val KEY_FONT_SCALE = "reader.fontScale"
        const val KEY_LINE_HEIGHT = "reader.lineHeight"
        const val KEY_SCROLL = "reader.scroll"
    }
}
