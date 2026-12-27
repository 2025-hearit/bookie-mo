package read.book.bookie.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.splash_session_expired
import bookie.shared.generated.resources.splash_sign_in_notice
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import read.book.bookie.shared.domain.auth.AuthRepository
import read.book.bookie.shared.presentation.conversation.ConversationRoute
import read.book.bookie.shared.presentation.home.HomeScreen
import read.book.bookie.shared.presentation.reader.ReaderRoute
import read.book.bookie.shared.presentation.library.LibraryScreen
import read.book.bookie.shared.presentation.sentences.SentencesScreen
import read.book.bookie.shared.presentation.splash.NoticeDialog
import read.book.bookie.shared.presentation.splash.SplashRoute

/** 서재 화면이 생기기 전까지 홈의 책 표지로 여는 책 */
private const val BOOK_ID = "demian"

private val LightColors =
    lightColorScheme(
        background = Color(0xFFF2F3F5),
        onBackground = Color(0xFF292E36),
        surface = Color(0xFFFAFBFC),
        onSurfaceVariant = Color(0xFF5E6775),
        outline = Color(0xFF8C99AD),
        outlineVariant = Color(0xFFC8CED7),
        primary = Color(0xFF43536B),
        onPrimary = Color.White,
    )

private val DarkColors =
    darkColorScheme(
        background = Color(0xFF171A1F),
        onBackground = Color(0xFFEDF0F4),
        surface = Color(0xFF22272F),
        onSurfaceVariant = Color(0xFFAAB2BE),
        outline = Color(0xFF8C99AD),
        outlineVariant = Color(0xFF3A414C),
        primary = Color(0xFFC2CBD8),
        onPrimary = Color(0xFF242B35),
    )

@Composable
internal fun BookieTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}

private enum class AppScreen {
    Splash,
    Home,
    Conversations,
    Reader,
    Library,
    Sentences,
}

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) {
    val darkTheme = isSystemInDarkTheme()
    val authRepository = koinInject<AuthRepository>()
    var screen by rememberSaveable {
        mutableStateOf(if (authRepository.isSignedIn()) AppScreen.Home else AppScreen.Splash)
    }
    var showSignInNotice by rememberSaveable { mutableStateOf(false) }
    var showSessionExpired by rememberSaveable { mutableStateOf(false) }
    val screenStateHolder = rememberSaveableStateHolder()
    val openHome: () -> Unit = { screen = AppScreen.Home }
    val openSentences: () -> Unit = { screen = AppScreen.Sentences }

    LaunchedEffect(authRepository) {
        authRepository.sessionExpired.collect {
            screen = AppScreen.Splash
            showSessionExpired = true
        }
    }

    BookieTheme(darkTheme) {
        systemBackHandler(
            screen == AppScreen.Library ||
                screen == AppScreen.Sentences ||
                screen == AppScreen.Reader,
            openHome,
        )
        when (screen) {
            AppScreen.Splash -> {
                SplashRoute(
                    darkTheme = darkTheme,
                    onHome = openHome,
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

            AppScreen.Reader ->
                ReaderRoute(
                    bookId = BOOK_ID,
                    onBack = openHome,
                )
        }

        if (showSignInNotice) {
            NoticeDialog(stringResource(Res.string.splash_sign_in_notice)) { showSignInNotice = false }
        }
        if (showSessionExpired) {
            NoticeDialog(stringResource(Res.string.splash_session_expired)) { showSessionExpired = false }
        }
    }
}
