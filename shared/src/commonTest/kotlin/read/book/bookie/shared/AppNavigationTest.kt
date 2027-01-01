package read.book.bookie.shared

import read.book.bookie.shared.AppDestination.Reader
import read.book.bookie.shared.AppDestination.Tab
import kotlin.test.Test
import kotlin.test.assertEquals

class AppNavigationTest {
    @Test
    fun `리더에서 뒤로 가면 진입한 탭으로 돌아간다`() {
        for (origin in listOf(Tab.Home, Tab.Library)) {
            val backStack = mutableListOf<AppDestination>(Tab.Home)
            val navigation = AppNavigation(backStack)
            navigation.selectTab(origin)
            val beforeReader = backStack.toList()

            navigation.openReader("demian")
            navigation.openReader("demian")

            assertEquals(beforeReader + Reader("demian"), backStack)
            navigation.goBack()
            assertEquals(beforeReader, backStack)
        }
    }

    @Test
    fun `탭을 전환한 뒤 뒤로 가면 홈으로 돌아간다`() {
        val backStack = mutableListOf<AppDestination>(Tab.Home)
        val navigation = AppNavigation(backStack)

        navigation.selectTab(Tab.Library)
        navigation.selectTab(Tab.Sentences)
        navigation.selectTab(Tab.Sentences)

        assertEquals(listOf<AppDestination>(Tab.Home, Tab.Sentences), backStack)
        navigation.goBack()
        navigation.goBack()
        assertEquals(listOf<AppDestination>(Tab.Home), backStack)
    }
}
