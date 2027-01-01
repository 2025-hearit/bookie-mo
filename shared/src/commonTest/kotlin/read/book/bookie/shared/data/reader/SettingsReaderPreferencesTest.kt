package read.book.bookie.shared.data.reader

import com.russhwolf.settings.MapSettings
import read.book.bookie.shared.domain.reader.SavedAnnotation
import read.book.bookie.shared.domain.reader.SavedPosition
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

    @Test
    fun `좋아요와 메모를 책마다 저장한다`() {
        val notes =
            listOf(
                SavedAnnotation("a1", "c1-p003", "c1-p003-s2", "첫 문장", liked = true, memo = null),
                SavedAnnotation("a2", "c2-p010", "c2-p010-s1", "둘째 문장", liked = false, memo = "다시 읽기"),
            )
        preferences.saveAnnotations("demian", notes)

        assertEquals(notes, preferences.loadAnnotations("demian"))
        assertTrue(preferences.loadAnnotations("other").isEmpty())
    }

    @Test
    fun `같은 책의 좋아요와 메모를 계정별로 분리한다`() {
        val first = SettingsReaderPreferences(settings, accountId = "first-user")
        val second = SettingsReaderPreferences(settings, accountId = "second-user")
        val note = SavedAnnotation("a1", "c1-p003", "c1-p003-s2", "첫 문장", liked = true, memo = "다시 읽기")
        first.saveAnnotations("demian", listOf(note))

        assertEquals(listOf(note), first.loadAnnotations("demian"))
        assertTrue(second.loadAnnotations("demian").isEmpty())
        assertTrue(preferences.loadAnnotations("demian").isEmpty())
    }

    @Test
    fun `문장 id 가 없는 예전 값은 버린다`() {
        settings.putString(
            "reader.annotations.demian",
            "[{\"id\":\"old\",\"paragraph\":\"c1-p001\",\"text\":\"문단\",\"liked\":true}," +
                "{\"id\":\"new\",\"paragraph\":\"c1-p001\",\"sentence\":\"c1-p001-s1\",\"text\":\"문장\",\"liked\":true}]",
        )
        assertEquals(listOf("new"), preferences.loadAnnotations("demian").map { it.id })
    }

    @Test
    fun `깨진 좋아요·메모 값이면 빈 목록으로 시작한다`() {
        settings.putString("reader.annotations.demian", "[{\"id\":1}]")
        assertTrue(preferences.loadAnnotations("demian").isEmpty())
    }
}
