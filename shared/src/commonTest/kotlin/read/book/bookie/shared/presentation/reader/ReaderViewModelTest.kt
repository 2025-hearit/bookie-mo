package read.book.bookie.shared.presentation.reader

import read.book.bookie.shared.domain.book.Book
import read.book.bookie.shared.domain.book.BookCharacter
import read.book.bookie.shared.domain.book.BookRepository
import read.book.bookie.shared.domain.book.Chapter
import read.book.bookie.shared.domain.book.Paragraph
import read.book.bookie.shared.domain.book.Sentence
import read.book.bookie.shared.domain.common.DataError
import read.book.bookie.shared.domain.reader.AnnotationRepository
import read.book.bookie.shared.domain.reader.RemoteAnnotation
import read.book.bookie.shared.domain.reader.ReaderPreferences
import read.book.bookie.shared.domain.reader.ReaderSettings
import read.book.bookie.shared.domain.reader.SavedAnnotation
import read.book.bookie.shared.domain.reader.SavedPosition
import read.book.bookie.shared.presentation.reader.share.ShareCharacter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    private class FakeRepository : BookRepository {
        var openError: Exception? = null
        var serverParagraph: String? = null
        val uploads = mutableListOf<Pair<String, String>>()
        val calls = mutableListOf<String>()

        override suspend fun openBook(bookId: String): Book {
            openError?.let { throw it }
            return book
        }

        override suspend fun currentParagraph(bookId: String) = serverParagraph

        override suspend fun saveProgress(
            bookId: String,
            current: String,
            furthest: String,
        ) {
            calls += "progress"
            uploads += current to furthest
        }

        override suspend fun characters(
            bookId: String,
            sentenceId: String,
        ): List<BookCharacter> {
            calls += "characters"
            return listOf(BookCharacter("mina", "미나", inScene = true), BookCharacter("kim", "김", inScene = false))
        }
    }

    private class FakeAnnotations : AnnotationRepository {
        var server = listOf<RemoteAnnotation>()
        var failing = false
        val calls = mutableListOf<String>()
        private var next = 0

        private fun call(name: String): String {
            if (failing) throw DataError.Network(Exception("offline"))
            calls += name
            return "an_${++next}"
        }

        override suspend fun annotations(bookId: String): List<RemoteAnnotation> {
            if (failing) throw DataError.Network(Exception("offline"))
            return server
        }

        override suspend fun like(
            bookId: String,
            sentenceId: String,
            text: String,
        ) = call("like:$sentenceId")

        override suspend fun createMemo(
            bookId: String,
            sentenceId: String,
            text: String,
            memo: String,
        ) = call("memo:$sentenceId:$memo")

        override suspend fun updateMemo(
            id: String,
            memo: String,
        ) {
            call("update:$id:$memo")
        }

        override suspend fun delete(id: String) {
            call("delete:$id")
        }
    }

    private class FakePreferences : ReaderPreferences {
        var settings = ReaderSettings()
        val positions = mutableMapOf<String, SavedPosition>()
        val bookmarks = mutableMapOf<String, List<SavedPosition>>()
        val annotations = mutableMapOf<String, List<SavedAnnotation>>()

        override fun loadSettings() = settings

        override fun saveSettings(value: ReaderSettings) {
            settings = value
        }

        override fun loadPosition(bookId: String) = positions[bookId]

        override fun savePosition(
            bookId: String,
            value: SavedPosition,
        ) {
            positions[bookId] = value
        }

        override fun loadBookmarks(bookId: String) = bookmarks[bookId].orEmpty()

        override fun saveBookmarks(
            bookId: String,
            value: List<SavedPosition>,
        ) {
            bookmarks[bookId] = value
        }

        override fun loadAnnotations(bookId: String) = annotations[bookId].orEmpty()

        override fun saveAnnotations(
            bookId: String,
            value: List<SavedAnnotation>,
        ) {
            annotations[bookId] = value
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val preferences = FakePreferences()
    private val remoteAnnotations = FakeAnnotations()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(): ReaderViewModel = ReaderViewModel("tale", repository, preferences, remoteAnnotations, appScope = this).also { advanceUntilIdle() }

    private fun ReaderViewModel.book() = (state.value.content as ReaderContent.Ready).book

    private val popup = PopupState("c1-p001", "c1-p001-s1", "하나.", anchorTop = 0f, anchorBottom = 10f)

    @Test
    fun `책을 열면 서버에 저장된 위치로 간다`() = runTest(dispatcher) {
        repository.serverParagraph = "c1-p002"
        val vm = newViewModel()
        assertEquals(vm.book().positionOf("c1-p002"), vm.state.value.position)
    }

    @Test
    fun `기기에 저장한 위치가 서버 위치보다 먼저다`() = runTest(dispatcher) {
        repository.serverParagraph = "c1-p002"
        preferences.positions["tale"] = SavedPosition("c1-p001", 0)
        val vm = newViewModel()
        assertEquals(vm.book().positionOf("c1-p001"), vm.state.value.position)
    }

    @Test
    fun `연결이 끊기면 연결 확인 문구를 보이고 다시 시도할 수 있다`() = runTest(dispatcher) {
        repository.openError = DataError.Network()
        val vm = newViewModel()
        assertEquals(ReaderContent.Error(LoadError.Network), vm.state.value.content)

        repository.openError = null
        vm.onIntent(ReaderIntent.Load)
        advanceUntilIdle()
        assertIs<ReaderContent.Ready>(vm.state.value.content)
    }

    @Test
    fun `그 밖의 실패는 잠시 뒤 다시 시도하라고 한다`() = runTest(dispatcher) {
        repository.openError = DataError.Http(500)
        assertEquals(ReaderContent.Error(LoadError.Unknown), newViewModel().state.value.content)
    }

    @Test
    fun `좋아요를 두 번 누르면 지워진다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        assertTrue(vm.state.value.annotations.single().liked)
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        assertTrue(vm.state.value.annotations.isEmpty())
    }

    @Test
    fun `서버의 좋아요·메모를 불러와 보여 준다`() = runTest(dispatcher) {
        remoteAnnotations.server =
            listOf(RemoteAnnotation("a1", "c1-p001-s1", memo = null), RemoteAnnotation("a2", "c1-p002-s1", memo = "생각"))
        val vm = newViewModel()
        val byId = vm.state.value.annotations.associateBy { it.sentenceId }
        assertTrue(byId.getValue("c1-p001-s1").liked)
        assertEquals("하나.", byId.getValue("c1-p001-s1").text)
        assertEquals("생각", byId.getValue("c1-p002-s1").memo)
        assertEquals("c1-p002", byId.getValue("c1-p002-s1").paragraphId)
    }

    @Test
    fun `좋아요를 누르면 서버에 올리고 다시 누르면 서버에서도 지운다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        advanceUntilIdle()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        advanceUntilIdle()
        assertEquals(listOf("like:c1-p001-s1", "delete:an_1"), remoteAnnotations.calls)
    }

    @Test
    fun `올리기 전에 좋아요를 다시 취소하면 서버에 아무것도 보내지 않는다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        advanceUntilIdle()
        assertTrue(remoteAnnotations.calls.isEmpty())
    }

    @Test
    fun `메모는 처음엔 만들고 고치면 바꾸고 비우면 지운다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.SaveMemo("c1-p001", "c1-p001-s1", "하나.", "생각"))
        advanceUntilIdle()
        vm.onIntent(ReaderIntent.SaveMemo("c1-p001", "c1-p001-s1", "하나.", "다른 생각"))
        advanceUntilIdle()
        vm.onIntent(ReaderIntent.SaveMemo("c1-p001", "c1-p001-s1", "하나.", " "))
        advanceUntilIdle()
        assertEquals(listOf("memo:c1-p001-s1:생각", "update:an_1:다른 생각", "delete:an_1"), remoteAnnotations.calls)
    }

    @Test
    fun `기기에만 있던 좋아요·메모는 책을 열 때 서버에 올린다`() = runTest(dispatcher) {
        preferences.annotations["tale"] = listOf(SavedAnnotation("x", "c1-p002", "c1-p002-s1", "둘.", liked = true, memo = "메모"))
        newViewModel()
        advanceUntilIdle()
        assertEquals(listOf("like:c1-p002-s1", "memo:c1-p002-s1:메모"), remoteAnnotations.calls)
    }

    @Test
    fun `서버에 닿지 않으면 기기에 저장한 좋아요를 그대로 보여 준다`() = runTest(dispatcher) {
        remoteAnnotations.failing = true
        preferences.annotations["tale"] = listOf(SavedAnnotation("x", "c1-p002", "c1-p002-s1", "둘.", liked = true, memo = null))
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        advanceUntilIdle()
        assertEquals(listOf("c1-p002-s1", "c1-p001-s1"), vm.state.value.annotations.map { it.sentenceId })
    }

    @Test
    fun `좋아요는 문장마다 따로 남는다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s2", "또 하나."))
        assertEquals(listOf("c1-p001-s1", "c1-p001-s2"), vm.state.value.annotations.map { it.sentenceId })

        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        assertEquals(listOf("또 하나."), vm.state.value.annotations.map { it.text })
        assertEquals(listOf("c1-p001-s2"), preferences.annotations["tale"].orEmpty().map { it.sentenceId })
    }

    @Test
    fun `멀리 이동하면 처음 읽던 곳을 남기고 닫으면 지운다`() = runTest(dispatcher) {
        val vm = newViewModel()
        val reading = ReadingPosition(0, 2, 0)
        vm.onIntent(ReaderIntent.MovePosition(reading))

        vm.onIntent(ReaderIntent.MarkReturnPoint)
        vm.onIntent(ReaderIntent.MovePosition(ReadingPosition(0, 3, 0)))
        // 한 번 더 옮겨 다녀도 처음 읽던 곳 그대로
        vm.onIntent(ReaderIntent.MarkReturnPoint)
        assertEquals(reading, vm.state.value.returnPoint)

        vm.onIntent(ReaderIntent.ClearReturnPoint)
        assertNull(vm.state.value.returnPoint)
    }

    @Test
    fun `빈 메모를 저장하면 메모가 지워진다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.SaveMemo("c1-p001", "c1-p001-s1", "하나.", " 생각 "))
        assertEquals("생각", vm.state.value.annotations.single().memo)
        vm.onIntent(ReaderIntent.SaveMemo("c1-p001", "c1-p001-s1", "하나.", " "))
        assertTrue(vm.state.value.annotations.isEmpty())
    }

    @Test
    fun `팝업을 열면 위치를 먼저 올리고 장면의 인물만 보여 준다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ChangeVisibleParagraphs("c1-p001", "c1-p002"))
        vm.onIntent(ReaderIntent.OpenPopup(popup))
        advanceUntilIdle()
        assertEquals(listOf("progress", "characters"), repository.calls)
        val characters = assertIs<PopupCharacters.Loaded>(vm.state.value.popup?.characters)
        assertEquals(listOf("미나"), characters.list.map { it.name })
    }

    @Test
    fun `보이는 문단은 잠시 머문 뒤 한 번만 올린다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ChangeVisibleParagraphs("c1-p001", "c1-p001"))
        advanceTimeBy(500)
        vm.onIntent(ReaderIntent.ChangeVisibleParagraphs("c1-p002", "c1-p002"))
        advanceUntilIdle()
        assertEquals(listOf("c1-p002" to "c1-p002"), repository.uploads)
    }

    @Test
    fun `글자 배치가 바뀌면 팝업을 닫고 테마만 바뀌면 그대로 둔다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenPopup(popup))
        vm.onIntent(ReaderIntent.ToggleTheme)
        assertEquals(popup.paragraphId, vm.state.value.popup?.paragraphId)
        assertEquals(!ReaderSettings().dark, preferences.settings.dark)

        vm.onIntent(ReaderIntent.ChangeSettings(vm.state.value.settings.copy(fontScale = 1.2f)))
        assertNull(vm.state.value.popup)
    }

    @Test
    fun `위치를 옮기면 문단 id로 기기에 저장한다`() = runTest(dispatcher) {
        val vm = newViewModel()
        val target = vm.book().positionOf("c1-p002")
        vm.onIntent(ReaderIntent.MovePosition(target))
        assertEquals(target, vm.state.value.position)
        assertEquals("c1-p002", preferences.positions["tale"]?.paragraphId)
    }

    @Test
    fun `인물을 고르면 안내 메시지를 한 번 보낸다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.SelectCharacter(BookCharacter("mina", "미나", inScene = true)))
        assertIs<ReaderEffect.CharacterChatUnavailable>(vm.effects.first())
    }

    @Test
    fun `공유를 누르면 팝업을 닫고 장 번호와 함께 카드 시트를 연다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenPopup(popup))
        vm.onIntent(ReaderIntent.OpenShare(popup))
        val share = vm.state.value.share
        assertNull(vm.state.value.popup)
        assertEquals(listOf("하나.", "또 하나."), share?.sentences)
        assertEquals(1, share?.chapterNumber)
        assertEquals("이야기", share?.bookTitle)
        assertEquals("tale", share?.bookId)
    }

    @Test
    fun `공유 카드에는 문단 처음이 아니라 누른 문장부터 들어간다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenShare(popup.copy(sentenceId = "c1-p001-s2", text = "또 하나.")))
        assertEquals(listOf("또 하나."), vm.state.value.share?.sentences)
    }

    @Test
    fun `고른 카드 스타일은 다음에 시트를 열 때도 남는다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenShare(popup))
        vm.onIntent(ReaderIntent.ChangeShareStyle(ShareCardStyle.Marker))
        vm.onIntent(ReaderIntent.DismissShare)
        assertNull(vm.state.value.share)
        vm.onIntent(ReaderIntent.OpenShare(popup))
        assertEquals(ShareCardStyle.Marker, vm.state.value.share?.style)
    }

    @Test
    fun `등록하지 않은 책의 카드에는 인물이 없고 고른 인물은 카드에 들어간다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenShare(popup))
        assertNull(vm.state.value.share?.character)
        vm.onIntent(ReaderIntent.ChangeShareCharacter(ShareCharacter.Kromer))
        assertEquals(ShareCharacter.Kromer, vm.state.value.share?.character)
    }

    @Test
    fun `판화 색은 리더 테마를 따르다가 고르고 나면 고른 색이 남는다`() = runTest(dispatcher) {
        val vm = newViewModel()
        val dark = vm.state.value.settings.dark
        vm.onIntent(ReaderIntent.OpenShare(popup))
        assertEquals(if (dark) ShareCardTone.Ink else ShareCardTone.Paper, vm.state.value.share?.tone)
        vm.onIntent(ReaderIntent.ToggleTheme)
        vm.onIntent(ReaderIntent.OpenShare(popup))
        assertEquals(if (dark) ShareCardTone.Paper else ShareCardTone.Ink, vm.state.value.share?.tone)
        vm.onIntent(ReaderIntent.ChangeShareTone(ShareCardTone.Book))
        vm.onIntent(ReaderIntent.DismissShare)
        vm.onIntent(ReaderIntent.OpenShare(popup))
        assertEquals(ShareCardTone.Book, vm.state.value.share?.tone)
    }

    @Test
    fun `저장하면 시트를 그대로 두고 안내한다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenShare(popup))
        vm.onIntent(ReaderIntent.ReportShareResult(ShareResult.Saved))
        assertNotNull(vm.state.value.share)
        assertEquals(ReaderEffect.ShareReported(ShareResult.Saved), vm.effects.first())
    }

    @Test
    fun `저장에 실패하면 시트를 그대로 두고 안내한다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.OpenShare(popup))
        vm.onIntent(ReaderIntent.ReportShareResult(ShareResult.SaveFailed))
        assertNotNull(vm.state.value.share)
        assertEquals(ReaderEffect.ShareReported(ShareResult.SaveFailed), vm.effects.first())
    }

    private companion object {
        val book =
            Book(
                id = "tale",
                rev = "r",
                title = "이야기",
                author = null,
                chapters =
                    listOf(
                        Chapter(
                            1,
                            "첫 장",
                            "r1",
                            listOf(
                                Paragraph("c1-p001", listOf(Sentence("c1-p001-s1", "하나."), Sentence("c1-p001-s2", "또 하나."))),
                                Paragraph("c1-p002", listOf(Sentence("c1-p002-s1", "둘."))),
                            ),
                        ),
                    ),
            )
    }

    @Test
    fun `책갈피를 꽂으면 저장하고 같은 화면에서 다시 누르면 뺀다`() = runTest(dispatcher) {
        val vm = newViewModel()
        // 마지막 페이지: 끝이 없다.
        val start = vm.book().positionOf("c1-p002")
        val end: ReadingPosition? = null

        vm.onIntent(ReaderIntent.ToggleBookmark(start, end))
        assertEquals(listOf(SavedPosition("c1-p002", 0)), vm.state.value.bookmarks)
        assertEquals(vm.state.value.bookmarks, preferences.bookmarks["tale"])

        vm.onIntent(ReaderIntent.ToggleBookmark(start, end))
        assertTrue(vm.state.value.bookmarks.isEmpty())
        assertEquals(emptyList(), preferences.bookmarks["tale"])
    }

    @Test
    fun `저장한 책갈피를 불러오고 목록에서 뺄 수 있다`() = runTest(dispatcher) {
        val mark = SavedPosition("c1-p001", 0)
        preferences.bookmarks["tale"] = listOf(mark)
        val vm = newViewModel()
        assertEquals(listOf(mark), vm.state.value.bookmarks)

        vm.onIntent(ReaderIntent.RemoveBookmark(mark))
        assertTrue(vm.state.value.bookmarks.isEmpty())
    }

    @Test
    fun `책을 열면 진행률을 계산한다`() = runTest(dispatcher) {
        val vm = newViewModel()
        assertEquals(0, vm.state.value.progress?.percent)
        assertNull(ReaderUiState().progress)
    }

    @Test
    fun `좋아요와 메모를 기기에 저장하고 다시 열면 불러온다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        vm.onIntent(ReaderIntent.SaveMemo("c1-p002", "c1-p002-s1", "둘.", "  기억할 문장  "))

        val saved = preferences.annotations["tale"].orEmpty()
        assertEquals(listOf("c1-p001" to true, "c1-p002" to false), saved.map { it.paragraphId to it.liked })
        assertEquals("기억할 문장", saved.last().memo)

        val reopened = newViewModel()
        assertEquals(vm.state.value.annotations, reopened.state.value.annotations)
    }

    @Test
    fun `좋아요를 지우면 저장된 것도 지운다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ToggleLike("c1-p001", "c1-p001-s1", "하나."))
        val id = vm.state.value.annotations.single().id
        vm.onIntent(ReaderIntent.DeleteAnnotation(id))
        assertEquals(emptyList(), preferences.annotations["tale"])
    }

    @Test
    fun `나가면 디바운스를 기다리지 않고 남은 위치를 올린다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ChangeVisibleParagraphs("c1-p002", "c1-p002"))
        advanceTimeBy(100)
        assertTrue(repository.uploads.isEmpty())

        vm.onIntent(ReaderIntent.Leave)
        advanceTimeBy(1)
        assertEquals(listOf("c1-p002" to "c1-p002"), repository.uploads)

        // 디바운스 업로드는 취소돼서 두 번 올리지 않는다.
        advanceUntilIdle()
        assertEquals(1, repository.uploads.size)
    }

    @Test
    fun `이미 올린 위치면 나갈 때 다시 올리지 않는다`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onIntent(ReaderIntent.ChangeVisibleParagraphs("c1-p002", "c1-p002"))
        advanceUntilIdle()
        vm.onIntent(ReaderIntent.Leave)
        advanceUntilIdle()
        assertEquals(1, repository.uploads.size)
    }
}
