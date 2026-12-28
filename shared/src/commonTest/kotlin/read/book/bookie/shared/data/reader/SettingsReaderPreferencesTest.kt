package read.book.bookie.shared.data.reader

import read.book.bookie.shared.domain.reader.SavedPosition
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
    fun `같은 책의 읽기 위치와 책갈피를 계정별로 저장한다`() {
        val legacyPosition = SavedPosition("c1-p001", 0)
        preferences.savePosition("demian", legacyPosition)
        preferences.saveBookmarks("demian", listOf(legacyPosition))

        val firstAccount = SettingsReaderPreferences(settings, accountId = "first-user")
        val secondAccount = SettingsReaderPreferences(settings, accountId = "second-user")
        assertNull(firstAccount.loadPosition("demian"))
        assertTrue(firstAccount.loadBookmarks("demian").isEmpty())

        val firstPosition = SavedPosition("c1-p002", 8)
        val secondPosition = SavedPosition("c2-p010", 4)
        firstAccount.savePosition("demian", firstPosition)
        firstAccount.saveBookmarks("demian", listOf(firstPosition))
        secondAccount.savePosition("demian", secondPosition)
        secondAccount.saveBookmarks("demian", listOf(secondPosition))

        val firstAccountAgain = SettingsReaderPreferences(settings, accountId = "first-user")
        assertEquals(firstPosition, firstAccountAgain.loadPosition("demian"))
        assertEquals(listOf(firstPosition), firstAccountAgain.loadBookmarks("demian"))
        assertEquals(secondPosition, secondAccount.loadPosition("demian"))
        assertEquals(listOf(secondPosition), secondAccount.loadBookmarks("demian"))
        assertEquals(legacyPosition, preferences.loadPosition("demian"))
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
