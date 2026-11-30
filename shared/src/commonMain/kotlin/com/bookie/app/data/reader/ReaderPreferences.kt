package com.bookie.app.data.reader

import com.bookie.app.presentation.reader.ReaderSettings
import com.russhwolf.settings.Settings

/** 읽던 위치. 판이 바뀌어도 찾을 수 있게 문단 id 로 저장한다. [offset] 은 문단 안 글자 위치. */
data class SavedPosition(val paragraphId: String, val offset: Int)

/**
 * 테마와 보기 설정, 마지막 읽은 위치를 저장한다.
 *
 * [Settings] 는 Android 에서는 SharedPreferences, iOS 에서는 NSUserDefaults 를 쓴다.
 * 좋아요·메모는 원본과 같이 메모리에만 둔다.
 */
class ReaderPreferences(private val settings: Settings) {

    fun loadSettings(): ReaderSettings {
        val default = ReaderSettings()
        return ReaderSettings(
            dark = settings.getBoolean(KEY_DARK, default.dark),
            fontScale = settings.getFloat(KEY_FONT_SCALE, default.fontScale),
            lineHeight = settings.getFloat(KEY_LINE_HEIGHT, default.lineHeight),
            scroll = settings.getBoolean(KEY_SCROLL, default.scroll),
        )
    }

    fun saveSettings(value: ReaderSettings) {
        settings.putBoolean(KEY_DARK, value.dark)
        settings.putFloat(KEY_FONT_SCALE, value.fontScale)
        settings.putFloat(KEY_LINE_HEIGHT, value.lineHeight)
        settings.putBoolean(KEY_SCROLL, value.scroll)
    }

    fun loadPosition(book: String): SavedPosition? {
        val paragraphId = settings.getStringOrNull(paragraphKey(book)) ?: return null
        return SavedPosition(paragraphId, settings.getInt(offsetKey(book), 0))
    }

    fun savePosition(book: String, value: SavedPosition) {
        settings.putString(paragraphKey(book), value.paragraphId)
        settings.putInt(offsetKey(book), value.offset)
    }

    private fun paragraphKey(book: String) = "reader.position.$book.paragraph"

    private fun offsetKey(book: String) = "reader.position.$book.offset"

    private companion object {
        const val KEY_DARK = "reader.dark"
        const val KEY_FONT_SCALE = "reader.fontScale"
        const val KEY_LINE_HEIGHT = "reader.lineHeight"
        const val KEY_SCROLL = "reader.scroll"
    }
}
