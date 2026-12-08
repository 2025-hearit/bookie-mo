package com.bookie.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.splash_confirm
import bookie.shared.generated.resources.splash_sign_in_notice
import com.bookie.app.data.conversation.SampleConversationRepository
import com.bookie.app.presentation.conversation.ConversationScreen
import com.bookie.app.presentation.splash.SplashScreen
import org.jetbrains.compose.resources.stringResource

private val LightColors =
    lightColorScheme(
        background = Color(0xFFF2F3F5),
        onBackground = Color(0xFF292E36),
        onSurfaceVariant = Color(0xFF5E6775),
        outline = Color(0xFF8C99AD),
        primary = Color(0xFF43536B),
        onPrimary = Color.White,
    )

private val DarkColors =
    darkColorScheme(
        background = Color(0xFF171A1F),
        onBackground = Color(0xFFEDF0F4),
        onSurfaceVariant = Color(0xFFAAB2BE),
        outline = Color(0xFF8C99AD),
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

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) {
    val darkTheme = isSystemInDarkTheme()
    var showConversations by rememberSaveable { mutableStateOf(false) }
    var showSignInNotice by rememberSaveable { mutableStateOf(false) }
    val returnHome: () -> Unit = { showConversations = false }

    BookieTheme(darkTheme) {
        systemBackHandler(showConversations, returnHome)
        if (showConversations) {
            ConversationScreen(
                repository = SampleConversationRepository,
                onHome = returnHome,
            )
            return@BookieTheme
        }

        SplashScreen(
            darkTheme = darkTheme,
            onStartConversation = { showConversations = true },
            onSignIn = { showSignInNotice = true },
        )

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

@Preview
@Composable
private fun AppPreview() {
    App()
}
