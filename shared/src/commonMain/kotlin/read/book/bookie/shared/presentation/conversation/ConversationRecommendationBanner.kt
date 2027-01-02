package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_recommendation_action
import bookie.shared.generated.resources.conversation_recommendation_description
import bookie.shared.generated.resources.conversation_recommendation_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.generated.resources.illustration_creature
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes

@Composable
internal fun ConversationRecommendationBanner(
    character: ConversationRecommendation,
    enabled: Boolean,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val portrait = rememberConversationImage(character.portraitUrl)
    val localCreature = character.bookId == "frankenstein" && character.characterId == "creature"
    val accent = character.color?.let(::conversationAccentColor)
    val startColor = accent ?: Color(0xFF6251B4)
    val endColor = accent?.let { lerp(it, Color.Black, 0.24f) } ?: Color(0xFF43378A)
    val brush =
        Brush.linearGradient(
            colors = listOf(startColor, endColor),
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .fillMaxWidth()
            .padding(top = 26.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onStart,
            ),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(brush, shape),
        )
        if (portrait != null || localCreature) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (-26).dp)
                    .size(width = 150.dp, height = 130.dp)
                    .clip(RoundedCornerShape(bottomEnd = 12.dp))
                    .clipToBounds(),
            ) {
                val imageModifier =
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .size(width = 126.dp, height = 330.dp)
                // 전신 그림에서 시안에 표시되는 상반신 영역만 보여준다.
                if (portrait != null) {
                    Image(portrait, null, imageModifier, contentScale = ContentScale.Fit)
                } else {
                    Image(
                        painter = painterResource(DesignSystemRes.drawable.illustration_creature),
                        contentDescription = null,
                        modifier = imageModifier,
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
        Column(
            Modifier
                .heightIn(min = 104.dp)
                .padding(start = 18.dp, end = if (portrait != null || localCreature) 132.dp else 18.dp, top = 16.dp, bottom = 12.dp),
        ) {
            Text(
                stringResource(Res.string.conversation_recommendation_title),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 19.sp,
            )
            Text(
                stringResource(
                    Res.string.conversation_recommendation_description,
                    character.bookTitle,
                    character.name,
                    subjectParticle(character.name),
                ),
                modifier = Modifier.padding(top = 4.dp),
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(Res.string.conversation_recommendation_action),
                modifier =
                    Modifier
                        .padding(top = 12.dp)
                        .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                color = Color.White.copy(alpha = if (enabled) 1f else 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
            )
        }
    }
}

internal fun conversationAccentColor(value: String): Color? {
    if (value.length != 7 || !value.startsWith('#')) return null
    return value.drop(1).toLongOrNull(16)?.let { Color(0xFF000000 or it) }
}

private fun subjectParticle(name: String): String {
    val last = name.lastOrNull() ?: return " 님이"
    if (last !in '가'..'힣') return " 님이"
    return if ((last - '가') % 28 == 0) "가" else "이"
}

@Preview(name = "Recommendation Banner Light", widthDp = 430, uiMode = 16)
@Preview(name = "Recommendation Banner Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationRecommendationBannerPreview() {
    ConversationTheme(isSystemInDarkTheme()) {
        Box(Modifier.background(MaterialTheme.colorScheme.background).padding(20.dp)) {
            ConversationRecommendationBanner(
                character =
                    ConversationRecommendation(
                        characterId = "creature",
                        name = "피조물",
                        bookId = "frankenstein",
                        bookTitle = "프랑켄슈타인",
                        portraitUrl = null,
                        color = null,
                    ),
                enabled = true,
                onStart = {},
            )
        }
    }
}
