package com.bookie.app.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_demian
import bookie.shared.generated.resources.conversation_glow_dark
import bookie.shared.generated.resources.conversation_glow_light
import bookie.shared.generated.resources.conversation_kromer
import bookie.shared.generated.resources.tab_conversation
import bookie.shared.generated.resources.tab_home
import bookie.shared.generated.resources.tab_library
import bookie.shared.generated.resources.tab_sentences
import com.bookie.app.presentation.conversation.ConversationHeader
import com.bookie.app.presentation.conversation.ConversationTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * 임시 홈. 피그마 「01 홈」의 틀만 옮겨 리더와 대화 화면으로 들어가는 입구 역할을 한다.
 * 실제 홈(오늘의 인물, 책 속 인물들, 스플래시)은 #13 에서 만든다.
 */
@Composable
internal fun HomeScreen(
    onOpenReader: () -> Unit,
    onOpenConversations: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    ConversationTheme(darkTheme) {
        val colors = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
            Box(Modifier.weight(1f)) {
                Image(
                    painterResource(if (darkTheme) Res.drawable.conversation_glow_dark else Res.drawable.conversation_glow_light),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .wrapContentSize(Alignment.TopEnd, unbounded = true)
                            .offset(x = 90.dp, y = (-80).dp)
                            .size(width = 300.dp, height = 280.dp),
                )
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(12.dp))
                    ConversationHeader(darkTheme)
                    Text(
                        "오늘은 누구와\n이야기해 볼까요?",
                        color = colors.onBackground,
                        fontSize = 26.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    ContinueReadingCard(onOpenReader, Modifier.padding(horizontal = 24.dp))

                    SectionTitle("이어서 대화하기", action = "전체", onAction = onOpenConversations)
                    ConversationShortcut(
                        avatar = Res.drawable.conversation_kromer,
                        name = "크로머",
                        book = "『데미안』",
                        message = "“그럼 증명해 봐. 내일 그 집 앞에서.”",
                        onClick = onOpenConversations,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
            HomeTabBar(onConversation = onOpenConversations)
        }
    }
}

/** 오늘의 책: 이어 읽기 카드. 누르면 리더를 연다. */
@Composable
private fun ContinueReadingCard(
    onOpenReader: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cream = Color(0xFFFFF6EC)
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3F6B55), Color(0xFF1F3B2F))))
            .clickable(onClick = onOpenReader)
            .padding(18.dp),
    ) {
        // 오른쪽 위에 비스듬히 놓인 책 표지
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-4).dp)
                .rotate(6f)
                .size(width = 64.dp, height = 88.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF2E5442))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                .padding(7.dp),
        ) {
            Column {
                Text("DEMIAN", color = cream.copy(alpha = 0.7f), fontSize = 5.sp, fontWeight = FontWeight.Bold)
                Text("데미안", color = cream, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 6.dp).size(34.dp).clip(CircleShape).background(cream))
        }

        Column {
            Text(
                "이어 읽기",
                color = cream,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(14.dp))
            Image(
                painterResource(Res.drawable.conversation_demian),
                contentDescription = null,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFC9D3DF)),
            )
            Spacer(Modifier.height(10.dp))
            Text("데미안", color = cream, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodyLarge)
            Text("헤르만 헤세 · 2장 카인", color = cream.copy(alpha = 0.7f), fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "“새는 알을 깨고 나온다. 알은 세계다.”",
                    color = cream,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "읽기",
                    color = Color(0xFF1F3B2F),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cream)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    action: String,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = colors.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(action, color = colors.outline, fontSize = 12.sp, modifier = Modifier.clickable(onClick = onAction))
    }
}

@Composable
private fun ConversationShortcut(
    avatar: DrawableResource,
    name: String,
    book: String,
    message: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(avatar), null, modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFD9C9B8)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = colors.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Text(book, color = colors.outline, fontSize = 11.sp)
            }
            Spacer(Modifier.height(3.dp))
            Text(message, color = colors.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

/** 하단 탭. 지금은 홈과 대화만 이동한다. */
@Composable
private fun HomeTabBar(onConversation: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth()) {
            HomeTab(Res.string.tab_home, selected = true, modifier = Modifier.weight(1f))
            HomeTab(Res.string.tab_conversation, modifier = Modifier.weight(1f), onClick = onConversation)
            HomeTab(Res.string.tab_library, modifier = Modifier.weight(1f))
            HomeTab(Res.string.tab_sentences, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun HomeTab(
    label: StringResource,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val icon =
        if (selected) {
            Modifier.background(colors.onBackground, RoundedCornerShape(8.dp))
        } else {
            Modifier.border(1.8.dp, colors.outline, RoundedCornerShape(8.dp))
        }
    Column(
        modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(top = 12.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(24.dp).then(icon))
        Text(
            stringResource(label),
            color = if (selected) colors.onBackground else colors.outline,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
