package read.book.bookie.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.data.auth.AuthStatus
import read.book.bookie.shared.presentation.conversation.ConversationRoute
import read.book.bookie.shared.presentation.home.HomeScreen
import read.book.bookie.shared.presentation.library.LibraryScreen
import read.book.bookie.shared.presentation.reader.ReaderRoute
import read.book.bookie.shared.presentation.sentences.SentencesScreen

/** 서재 화면이 생기기 전까지 홈의 책 표지로 여는 책 */
private const val BOOK_ID = "demian"

private enum class AppScreen {
    Home,
    Conversations,
    Reader,
    Library,
    Sentences,
}

@Composable
internal fun BookieApp(
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
    onLogout: (() -> Unit)? = null,
    readerSession: AuthStatus.SignedIn? = null,
    onSignInRequired: (() -> Unit)? = null,
) {
    val darkTheme = isSystemInDarkTheme()
    var screen by rememberSaveable { mutableStateOf(AppScreen.Home) }
    val screenStateHolder = rememberSaveableStateHolder()
    val openHome: () -> Unit = { screen = AppScreen.Home }
    val openSentences: () -> Unit = { screen = AppScreen.Sentences }
    val openConversations: () -> Unit = onSignInRequired ?: { screen = AppScreen.Conversations }
    val openReader: () -> Unit = onSignInRequired ?: { screen = AppScreen.Reader }

    BookieTheme(darkTheme) {
        systemBackHandler(
            screen == AppScreen.Library ||
                screen == AppScreen.Sentences ||
                screen == AppScreen.Reader,
            openHome,
        )
        when (screen) {
            AppScreen.Home -> {
                screenStateHolder.SaveableStateProvider(AppScreen.Home.name) {
                    HomeScreen(
                        darkTheme = darkTheme,
                        onConversations = openConversations,
                        onOpenBook = openReader,
                        onLibrary = { screen = AppScreen.Library },
                        onSentences = openSentences,
                        onLogout = onLogout,
                        onSignIn = onSignInRequired,
                    )
                }
            }

            AppScreen.Conversations -> {
                ConversationRoute(
                    systemBackHandler = systemBackHandler,
                    onHome = openHome,
                    onLibrary = { screen = AppScreen.Library },
                    onSentences = openSentences,
                )
            }

            AppScreen.Library -> {
                screenStateHolder.SaveableStateProvider(AppScreen.Library.name) {
                    LibraryScreen(
                        darkTheme = darkTheme,
                        onHome = openHome,
                        onConversations = openConversations,
                        onSentences = openSentences,
                    )
                }
            }

            AppScreen.Sentences -> {
                screenStateHolder.SaveableStateProvider(AppScreen.Sentences.name) {
                    SentencesScreen(
                        darkTheme = darkTheme,
                        onHome = openHome,
                        onConversations = openConversations,
                        onLibrary = { screen = AppScreen.Library },
                    )
                }
            }

            AppScreen.Reader -> {
                ReaderRoute(
                    bookId = BOOK_ID,
                    onBack = openHome,
                    session = readerSession,
                )
            }
        }
    }
}
