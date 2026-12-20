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
import bookie.shared.generated.resources.store_open
import com.bookie.app.data.conversation.SampleConversationRepository
import com.bookie.app.data.platform.getPlatform
import com.bookie.app.domain.greeting.sayHello
import com.bookie.app.presentation.conversation.ConversationScreen
import com.bookie.app.presentation.store.LocalBookStore
import com.bookie.app.presentation.store.StoreScreen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun App(systemBackHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> }) {
    MaterialTheme {
        var showContent by remember { mutableStateOf(false) }
        var showConversations by rememberSaveable { mutableStateOf(false) }
        // 임시 진입점. 홈(#13)·서재가 생기면 책 카드의 '사기'와 리더의 잠긴 장(LockedBookPurchase)으로 옮긴다.
        val bookStore = LocalBookStore.current
        var showStore by rememberSaveable { mutableStateOf(false) }
        val returnHome: () -> Unit = {
            showConversations = false
            showStore = false
        }
        systemBackHandler(showConversations || showStore, returnHome)

        if (showStore && bookStore != null) {
            StoreScreen(viewModel = bookStore, onBack = returnHome)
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
            if (bookStore != null) {
                Button(onClick = { showStore = true }) {
                    Text(stringResource(Res.string.store_open))
                }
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
