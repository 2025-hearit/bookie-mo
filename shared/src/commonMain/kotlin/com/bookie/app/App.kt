package com.bookie.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.compose_multiplatform
import bookie.shared.generated.resources.open_conversation
import bookie.shared.generated.resources.open_reader
import com.bookie.app.data.conversation.SampleConversationRepository
import com.bookie.app.data.platform.getPlatform
import com.bookie.app.domain.greeting.sayHello
import com.bookie.app.presentation.conversation.ConversationScreen
import com.bookie.app.presentation.reader.ReaderRoute
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** 서재 화면이 생기기 전까지 `책 읽기` 로 여는 책 */
private const val BOOK_ID = "demian"

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) {
    MaterialTheme {
        var showContent by remember { mutableStateOf(false) }
        var showConversations by rememberSaveable { mutableStateOf(false) }
        var showReader by rememberSaveable { mutableStateOf(false) }
        val returnHome: () -> Unit = {
            showConversations = false
            showReader = false
        }
        systemBackHandler(showConversations || showReader, returnHome)

        if (showReader) {
            ReaderRoute(
                bookId = BOOK_ID,
                onBack = returnHome,
            )
            return@MaterialTheme
        }

        if (showConversations) {
            ConversationScreen(
                repository = SampleConversationRepository,
                onHome = returnHome,
            )
            return@MaterialTheme
        }

        Column(
            modifier =
                Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .safeContentPadding()
                    .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = { showContent = !showContent }) {
                Text("Click me!")
            }
            Button(onClick = { showConversations = true }) {
                Text(stringResource(Res.string.open_conversation))
            }
            Button(onClick = { showReader = true }) {
                Text(stringResource(Res.string.open_reader))
            }
            AnimatedVisibility(showContent) {
                val greeting = remember { sayHello(getPlatform().name) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(painterResource(Res.drawable.compose_multiplatform), null)
                    Text("Compose: $greeting")
                }
            }
        }
    }
}

@Preview
@Composable
private fun AppPreview() {
    App()
}
