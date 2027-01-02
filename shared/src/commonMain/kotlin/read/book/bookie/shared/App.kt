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

/** 지금 리더로 읽을 수 있는 책 */
private const val BOOK_ID = "demian"

private enum class AppScreen {
    Home,
    Conversations,
    Reader,
    Library,
    Sentences,
}

/**
 * @param onSignIn 비회원이 설정에서 로그인을 고를 때
 * @param onSignInRequired 비회원이 로그인해야 쓸 수 있는 대화나 책을 열 때. 로그인했으면 null
 */
@Composable
internal fun BookieApp(
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
    onLogout: (() -> Unit)? = null,
    readerSession: AuthStatus.SignedIn? = null,
    onSignIn: (() -> Unit)? = null,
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
                        // 아직 읽을 수 없는 책은 서재로 보낸다.
                        onOpenBook = { bookId -> if (bookId == BOOK_ID) openReader() else screen = AppScreen.Library },
                        onLibrary = { screen = AppScreen.Library },
                        onSentences = openSentences,
                        onLogout = onLogout,
                        onSignIn = onSignIn,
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
