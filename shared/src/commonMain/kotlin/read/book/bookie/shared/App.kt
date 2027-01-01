package read.book.bookie.shared

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.compose.serialization.serializers.SnapshotStateListSerializer
import kotlinx.serialization.Serializable
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.AppDestination.Reader
import read.book.bookie.shared.AppDestination.Tab
import read.book.bookie.shared.data.auth.AuthStatus
import read.book.bookie.shared.presentation.common.SystemBarsAppearance
import read.book.bookie.shared.presentation.conversation.ConversationRoute
import read.book.bookie.shared.presentation.home.HomeScreen
import read.book.bookie.shared.presentation.library.LibraryScreen
import read.book.bookie.shared.presentation.reader.ReaderRoute
import read.book.bookie.shared.presentation.sentences.SentencesScreen

private const val DEMIAN_BOOK_ID = "demian"

@Serializable
internal sealed interface AppDestination : NavKey {
    @Serializable
    enum class Tab : AppDestination {
        Home,
        Conversations,
        Library,
        Sentences,
    }

    @Serializable
    data class Reader(
        val bookId: String,
    ) : AppDestination
}

internal class AppNavigation(
    private val backStack: MutableList<AppDestination>,
) {
    fun selectTab(tab: Tab) {
        if (backStack.last() == tab) return
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (tab != Tab.Home) backStack.add(tab)
    }

    fun openReader(bookId: String) {
        if (backStack.last() is Tab) backStack.add(Reader(bookId))
    }

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }
}

@Composable
internal fun BookieApp(
    onLogout: (() -> Unit)? = null,
    readerSession: AuthStatus.SignedIn? = null,
    onSignInRequired: (() -> Unit)? = null,
) {
    val systemDarkTheme = isSystemInDarkTheme()
    val backStack =
        rememberSerializable(serializer = SnapshotStateListSerializer<AppDestination>()) {
            mutableStateListOf<AppDestination>(Tab.Home)
        }
    // 탭 전환으로 백스택에서 제거된 화면도 검색어와 스크롤 위치를 복원한다.
    val screenStateHolder = rememberSaveableStateHolder()
    val navigation = AppNavigation(backStack)

    val openHome: () -> Unit = { navigation.selectTab(Tab.Home) }
    val openLibrary: () -> Unit = { navigation.selectTab(Tab.Library) }
    val openSentences: () -> Unit = { navigation.selectTab(Tab.Sentences) }
    val openConversations: () -> Unit = onSignInRequired ?: { navigation.selectTab(Tab.Conversations) }
    val openReader: () -> Unit = onSignInRequired ?: { navigation.openReader(DEMIAN_BOOK_ID) }

    BookieTheme(systemDarkTheme) {
        if (backStack.last() !is Reader) {
            SystemBarsAppearance(dark = systemDarkTheme)
        }
        NavDisplay(
            backStack = backStack,
            onBack = navigation::goBack,
            transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            entryProvider = { destination ->
                NavEntry(destination) {
                    val darkTheme = isSystemInDarkTheme()
                    when (destination) {
                        Tab.Home -> {
                            screenStateHolder.SaveableStateProvider(Tab.Home.name) {
                                HomeScreen(
                                    darkTheme = darkTheme,
                                    onConversations = openConversations,
                                    onOpenBook = openReader,
                                    onLibrary = openLibrary,
                                    onSentences = openSentences,
                                    onLogout = onLogout,
                                    onSignIn = onSignInRequired,
                                )
                            }
                        }

                        Tab.Conversations -> {
                            ConversationRoute(
                                onHome = openHome,
                                onLibrary = openLibrary,
                                onSentences = openSentences,
                            )
                        }

                        Tab.Library -> {
                            screenStateHolder.SaveableStateProvider(Tab.Library.name) {
                                LibraryScreen(
                                    darkTheme = darkTheme,
                                    onHome = openHome,
                                    onConversations = openConversations,
                                    onSentences = openSentences,
                                    onOpenDemian = openReader,
                                )
                            }
                        }

                        Tab.Sentences -> {
                            screenStateHolder.SaveableStateProvider(Tab.Sentences.name) {
                                SentencesScreen(
                                    darkTheme = darkTheme,
                                    onHome = openHome,
                                    onConversations = openConversations,
                                    onLibrary = openLibrary,
                                )
                            }
                        }

                        is Reader -> {
                            ReaderRoute(
                                bookId = destination.bookId,
                                onBack = navigation::goBack,
                                session = readerSession,
                            )
                        }
                    }
                }
            },
        )
    }
}
