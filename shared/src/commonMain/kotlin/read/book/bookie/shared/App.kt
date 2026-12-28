package read.book.bookie.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.splash_confirm
import bookie.shared.generated.resources.splash_sign_in_notice
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.foundation.BookieTheme
import read.book.bookie.shared.presentation.conversation.ConversationRoute
import read.book.bookie.shared.presentation.home.HomeScreen
import read.book.bookie.shared.presentation.library.LibraryScreen
import read.book.bookie.shared.presentation.reader.ReaderRoute
import read.book.bookie.shared.presentation.sentences.SentencesScreen
import read.book.bookie.shared.presentation.splash.SplashScreen

/** 서재 화면이 생기기 전까지 홈의 책 표지로 여는 책 */
private const val BOOK_ID = "demian"

private enum class AppScreen {
    Splash,
    Home,
    Conversations,
    Reader,
    Library,
    Sentences,
}

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) =
    BookieApp(systemBackHandler = systemBackHandler)

@Composable
internal fun BookieApp(
    systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit,
    onLogout: (() -> Unit)? = null,
    readerAccountId: String? = null,
) {
    val darkTheme = isSystemInDarkTheme()
    var screen by rememberSaveable { mutableStateOf(if (onLogout == null) AppScreen.Splash else AppScreen.Home) }
    var showSignInNotice by rememberSaveable { mutableStateOf(false) }
    val screenStateHolder = rememberSaveableStateHolder()
    val openHome: () -> Unit = { screen = AppScreen.Home }
    val openSentences: () -> Unit = { screen = AppScreen.Sentences }

    BookieTheme(darkTheme) {
        systemBackHandler(
            screen == AppScreen.Library ||
                screen == AppScreen.Sentences ||
                screen == AppScreen.Reader,
            openHome,
        )
        when (screen) {
            AppScreen.Splash -> {
                SplashScreen(
                    darkTheme = darkTheme,
                    onStartConversation = openHome,
                    onSignIn = { showSignInNotice = true },
                )
            }

            AppScreen.Home -> {
                screenStateHolder.SaveableStateProvider(AppScreen.Home.name) {
                    HomeScreen(
                        darkTheme = darkTheme,
                        onConversations = { screen = AppScreen.Conversations },
                        onOpenBook = { screen = AppScreen.Reader },
                        onLibrary = { screen = AppScreen.Library },
                        onSentences = openSentences,
                        onLogout = onLogout,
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
                        onConversations = { screen = AppScreen.Conversations },
                        onSentences = openSentences,
                    )
                }
            }

            AppScreen.Sentences -> {
                screenStateHolder.SaveableStateProvider(AppScreen.Sentences.name) {
                    SentencesScreen(
                        darkTheme = darkTheme,
                        onHome = openHome,
                        onConversations = { screen = AppScreen.Conversations },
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

        if (showSignInNotice) {
            AlertDialog(
                onDismissRequest = { showSignInNotice = false },
                text = { Text(stringResource(Res.string.splash_sign_in_notice)) },
                confirmButton = {
                    TextButton(onClick = { showSignInNotice = false }) {
                        Text(stringResource(Res.string.splash_confirm))
                    }
                },
            )
        }
    }
}
