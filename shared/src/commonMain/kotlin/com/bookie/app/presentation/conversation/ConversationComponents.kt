package com.bookie.app.presentation.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_cover_ring
import bookie.shared.generated.resources.conversation_darcy
import bookie.shared.generated.resources.conversation_demian
import bookie.shared.generated.resources.conversation_elizabeth
import bookie.shared.generated.resources.conversation_filter_all
import bookie.shared.generated.resources.conversation_glow_dark
import bookie.shared.generated.resources.conversation_glow_light
import bookie.shared.generated.resources.conversation_gregor
import bookie.shared.generated.resources.conversation_kromer
import bookie.shared.generated.resources.conversation_recommendation_action
import bookie.shared.generated.resources.conversation_recommendation_description
import bookie.shared.generated.resources.conversation_recommendation_title
import bookie.shared.generated.resources.conversation_unread_dot
import bookie.shared.generated.resources.ic_setting
import bookie.shared.generated.resources.settings
import bookie.shared.generated.resources.tab_conversation
import bookie.shared.generated.resources.tab_home
import bookie.shared.generated.resources.tab_library
import bookie.shared.generated.resources.tab_sentences
import bookie.shared.generated.resources.unbounded_bold
import com.bookie.app.domain.conversation.ConversationCharacter
import com.bookie.app.presentation.account.LocalOpenAccount
import com.bookie.app.presentation.common.noRippleSelectable
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val RecommendationTextColor = Color(0xFFFFF6EC)

@Composable
internal fun ConversationHeader(darkTheme: Boolean) {
    val colors = MaterialTheme.colorScheme
    val wordmarkFont = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold))
    val settingsLabel = stringResource(Res.string.settings)
    val openAccount = LocalOpenAccount.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(28.dp).background(colors.inverseSurface, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "B",
                color = colors.inverseOnSurface,
                fontFamily = wordmarkFont,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
        Text(
            text = "Bookie",
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            color = colors.onBackground,
            fontFamily = wordmarkFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.72).sp,
        )
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surface, CircleShape)
                    .then(
                        if (openAccount != null) {
                            Modifier
                                .clickable(role = Role.Button, onClick = openAccount)
                                .semantics { contentDescription = settingsLabel }
                        } else {
                            // 로그인 없이 그릴 때(iOS, 프리뷰)는 아직 열 화면이 없다.
                            Modifier.semantics {
                                contentDescription = settingsLabel
                                role = Role.Button
                                disabled()
                            }
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_setting),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (darkTheme) colors.onBackground else Color.Unspecified,
            )
        }
    }
}

@Composable
internal fun ConversationFilter(
    label: String,
    selected: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val border = if (selected || darkTheme) Modifier else Modifier.border(1.dp, colors.outlineVariant, shape)
    Box(
        modifier =
            Modifier
                .heightIn(min = 48.dp)
                .noRippleSelectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.inverseOnSurface else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            modifier =
                Modifier
                    .background(if (selected) colors.inverseSurface else colors.surface, shape)
                    .then(border)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
        )
    }
}

@Composable
internal fun CharacterRecommendation(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .clip(RoundedCornerShape(6.dp))
                .drawWithCache {
                    // Figma's 165° gradient uses the projection of both bounds on its axis.
                    val direction = Offset(0.258f, 0.966f)
                    val halfLength = (size.width * direction.x + size.height * direction.y) / 2
                    val center = Offset(size.width / 2, size.height / 2)
                    val gradient =
                        Brush.linearGradient(
                            0f to Color(0xFF3A2F5C),
                            0.71429f to Color(0xFF2A2342),
                            start = center - direction * halfLength,
                            end = center + direction * halfLength,
                        )
                    onDrawBehind { drawRect(gradient) }
                },
    ) {
        Box(Modifier.matchParentSize()) {
            ConversationArtwork(
                resource = if (darkTheme) Res.drawable.conversation_glow_dark else Res.drawable.conversation_glow_light,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .wrapContentSize(Alignment.TopEnd, unbounded = true)
                        .offset(x = 90.dp, y = (-80).dp)
                        .size(width = 300.dp, height = 280.dp),
            )
        }
        FrankensteinCover(
            darkTheme = darkTheme,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-24).dp, y = 17.dp),
        )
        Column(Modifier.padding(start = 20.dp, end = 96.dp, top = 12.dp, bottom = 12.dp)) {
            Text(
                text = stringResource(Res.string.conversation_recommendation_title),
                color = RecommendationTextColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
            )
            Text(
                text = stringResource(Res.string.conversation_recommendation_description),
                modifier = Modifier.padding(top = 3.dp),
                color = RecommendationTextColor.copy(alpha = 0.75f),
                fontSize = 13.sp,
                lineHeight = 16.sp,
            )
            Text(
                text = stringResource(Res.string.conversation_recommendation_action),
                modifier =
                    Modifier
                        .padding(top = 16.dp)
                        .widthIn(min = 86.dp)
                        .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                color = RecommendationTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FrankensteinCover(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(3.dp)
    val shadowColor = Color.Black.copy(alpha = if (darkTheme) 0.4f else 0.22f)
    Box(
        modifier =
            modifier
                .size(width = 58.dp, height = 84.dp)
                .rotate(6f)
                .shadow(4.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
                .background(
                    Brush.verticalGradient(0f to Color(0xFF54419D), 0.55f to Color(0xFF4B3A8C), 1f to Color(0xFF413278)),
                ).semantics { hideFromAccessibility() },
    ) {
        ConversationArtwork(
            resource = Res.drawable.conversation_cover_ring,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = 43.68.dp).size(34.8.dp),
        )
        Text(
            text = "FRANKENSTEIN",
            modifier = Modifier.offset(x = 4.83.dp, y = 5.32.dp),
            color = RecommendationTextColor.copy(alpha = 0.85f),
            fontFamily = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold)),
            fontSize = 2.9.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 3.34.sp,
            letterSpacing = 0.058.sp,
            maxLines = 1,
        )
        Text(
            text = "프랑켄슈타인",
            modifier = Modifier.offset(x = 4.83.dp, y = 10.15.dp),
            color = RecommendationTextColor,
            fontSize = 7.25.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 8.56.sp,
            letterSpacing = (-0.29).sp,
            maxLines = 1,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.1f), 1f to Color.Transparent)),
        )
    }
}

@Composable
internal fun ConversationTabBar(
    hasUnread: Boolean,
    onHome: () -> Unit,
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            ConversationTab(Res.string.tab_home, Modifier.weight(1f), onClick = onHome)
            ConversationTab(Res.string.tab_conversation, Modifier.weight(1f), selected = true, hasUnread = hasUnread)
            ConversationTab(Res.string.tab_library, Modifier.weight(1f))
            ConversationTab(Res.string.tab_sentences, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ConversationTab(
    label: StringResource,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    hasUnread: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val iconStyle =
        if (selected) {
            Modifier.background(colors.onBackground, CircleShape)
        } else {
            Modifier.border(1.8.dp, colors.outline, RoundedCornerShape(8.dp))
        }
    Column(
        modifier =
            modifier
                .selectable(selected, enabled = selected || onClick != null, role = Role.Tab, onClick = { onClick?.invoke() })
                .padding(top = 15.dp, bottom = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(24.dp).then(iconStyle)) {
            if (hasUnread) {
                ConversationArtwork(
                    resource = Res.drawable.conversation_unread_dot,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-3).dp).size(8.dp),
                )
            }
        }
        Text(
            text = stringResource(label),
            color = if (selected) colors.onBackground else colors.outline,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            lineHeight = 14.sp,
        )
    }
}

private data class AvatarStyle(
    val image: DrawableResource,
    val background: Color,
)

@Composable
internal fun ConversationAvatar(character: ConversationCharacter) {
    val avatar =
        when (character) {
            ConversationCharacter.KROMER -> AvatarStyle(Res.drawable.conversation_kromer, Color(0xFFDCCFC2))
            ConversationCharacter.DEMIAN -> AvatarStyle(Res.drawable.conversation_demian, Color(0xFFC9D2E3))
            ConversationCharacter.ELIZABETH -> AvatarStyle(Res.drawable.conversation_elizabeth, Color(0xFFF2D3C2))
            ConversationCharacter.GREGOR -> AvatarStyle(Res.drawable.conversation_gregor, Color(0xFFF3E2A0))
            ConversationCharacter.DARCY -> AvatarStyle(Res.drawable.conversation_darcy, Color(0xFFBFCDE8))
        }
    ConversationArtwork(
        resource = avatar.image,
        modifier = Modifier.size(56.dp).clip(CircleShape).background(avatar.background),
    )
}

@Composable
private fun ConversationArtwork(
    resource: DrawableResource,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(resource),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.FillBounds,
    )
}

@Composable
private fun ConversationComponentPreview(content: @Composable (darkTheme: Boolean) -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    ConversationTheme(darkTheme) {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            content(darkTheme)
        }
    }
}

@Preview(name = "Header Light", widthDp = 430, uiMode = 16)
@Preview(name = "Header Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationHeaderPreview() {
    ConversationComponentPreview { darkTheme -> ConversationHeader(darkTheme) }
}

@Preview(name = "Filters Light", widthDp = 430, uiMode = 16)
@Preview(name = "Filters Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationFilterPreview() {
    ConversationComponentPreview { darkTheme ->
        var selectedBook by remember { mutableStateOf<String?>(null) }
        Row(
            modifier = Modifier.padding(horizontal = 24.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ConversationFilter(stringResource(Res.string.conversation_filter_all), selectedBook == null, darkTheme) {
                selectedBook = null
            }
            persistentListOf("데미안", "오만과 편견", "변신").forEach { bookTitle ->
                ConversationFilter(bookTitle, selectedBook == bookTitle, darkTheme) {
                    selectedBook = bookTitle
                }
            }
        }
    }
}

@Preview(name = "Recommendation Light", widthDp = 430, uiMode = 16)
@Preview(name = "Recommendation Dark", widthDp = 430, uiMode = 32)
@Composable
private fun CharacterRecommendationPreview() {
    ConversationComponentPreview { darkTheme ->
        CharacterRecommendation(darkTheme, Modifier.padding(20.dp))
    }
}

@Preview
@Composable
private fun FrankensteinCoverPreview() {
    ConversationComponentPreview { darkTheme ->
        FrankensteinCover(darkTheme, Modifier.padding(12.dp))
    }
}

@Preview(name = "Tab Bar Light", widthDp = 430, uiMode = 16)
@Preview(name = "Tab Bar Dark", widthDp = 430, uiMode = 32)
@Composable
private fun ConversationTabBarPreview() {
    ConversationComponentPreview {
        ConversationTabBar(hasUnread = true, onHome = {})
    }
}

@Preview(widthDp = 216)
@Composable
private fun ConversationTabPreview() {
    ConversationComponentPreview {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            ConversationTab(Res.string.tab_home, Modifier.weight(1f), onClick = {})
            ConversationTab(Res.string.tab_conversation, Modifier.weight(1f), selected = true, hasUnread = true)
        }
    }
}

@Preview
@Composable
private fun ConversationAvatarPreview() {
    ConversationComponentPreview {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ConversationCharacter.entries.forEach { ConversationAvatar(it) }
        }
    }
}
