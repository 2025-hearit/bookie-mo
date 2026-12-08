package com.bookie.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.bookie.app.data.conversation.SampleConversationRepository
import com.bookie.app.presentation.conversation.ConversationScreen
import com.bookie.app.presentation.home.HomeScreen
import com.bookie.app.presentation.reader.ReaderRoute

/** 서재 화면이 생기기 전까지 홈의 「이어 읽기」로 여는 책 */
private const val BOOK_ID = "demian"

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) {
    MaterialTheme {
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

        HomeScreen(
            onOpenReader = { showReader = true },
            onOpenConversations = { showConversations = true },
        )
    }
}

@Preview
@Composable
private fun AppPreview() {
    App()
}
