package read.book.bookie.shared.data.reader

import read.book.bookie.shared.domain.reader.SavedAnnotation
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
