package read.book.bookie.shared.data.reader

import read.book.bookie.shared.domain.reader.SavedPosition
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsReaderPreferencesTest {
    private val settings = MapSettings()
    private val preferences = SettingsReaderPreferences(settings)

    @Test
    fun `책갈피를 책마다 순서대로 저장한다`() {
        val marks = listOf(SavedPosition("c1-p003", 0), SavedPosition("c2-p010", 42))
        preferences.saveBookmarks("demian", marks)

        assertEquals(marks, preferences.loadBookmarks("demian"))
        assertTrue(preferences.loadBookmarks("other").isEmpty())
    }

    @Test
    fun `모두 지우면 키도 지운다`() {
        preferences.saveBookmarks("demian", listOf(SavedPosition("c1-p003", 0)))
        preferences.saveBookmarks("demian", emptyList())

        assertTrue(preferences.loadBookmarks("demian").isEmpty())
        assertTrue(settings.keys.none { it.startsWith("reader.bookmarks") })
    }

    @Test
    fun `깨진 값이면 책갈피 없이 시작한다`() {
        settings.putString("reader.bookmarks.demian", "{not json")
        assertTrue(preferences.loadBookmarks("demian").isEmpty())
    }
}
