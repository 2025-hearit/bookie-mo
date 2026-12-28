package read.book.bookie.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.auth_apple_unavailable
import bookie.shared.generated.resources.auth_google_unavailable
import org.jetbrains.compose.resources.StringResource
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.presentation.auth.LoginScreen
import read.book.bookie.shared.presentation.conversation.ConversationRoute
import read.book.bookie.shared.presentation.home.HomeScreen
import read.book.bookie.shared.presentation.library.LibraryScreen
import read.book.bookie.shared.presentation.reader.ReaderRoute
import read.book.bookie.shared.presentation.sentences.SentencesScreen

/** 서재 화면이 생기기 전까지 홈의 책 표지로 여는 책 */
private const val BOOK_ID = "demian"

private enum class AppScreen {
    Login,
    Home,
    Conversations,
    Reader,
    Library,
    Sentences,
}

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) =
    BookieApp(systemBackHandler = systemBackHandler, startAtLogin = true)

@Composable
internal fun BookieApp(
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
    onLogout: (() -> Unit)? = null,
    readerAccountId: String? = null,
    onSignInRequired: (() -> Unit)? = null,
    startAtLogin: Boolean = false,
) {
    val darkTheme = isSystemInDarkTheme()
    var screen by rememberSaveable { mutableStateOf(if (startAtLogin) AppScreen.Login else AppScreen.Home) }
    var loginNotice by remember { mutableStateOf<StringResource?>(null) }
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
            AppScreen.Login -> {
                LoginScreen(
                    darkTheme = darkTheme,
                    onAppleSignIn = { loginNotice = Res.string.auth_apple_unavailable },
                    onGoogleSignIn = { loginNotice = Res.string.auth_google_unavailable },
                    onContinueAsGuest = openHome,
                    error = loginNotice,
                )
            }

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
                    accountId = readerAccountId,
                )
            }
        }
    }
}
