package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_book_title_format
import bookie.shared.generated.resources.conversation_empty
import bookie.shared.generated.resources.conversation_empty_all_characters
import bookie.shared.generated.resources.conversation_empty_less_characters
import bookie.shared.generated.resources.conversation_empty_other_characters
import bookie.shared.generated.resources.conversation_empty_reading_book
import bookie.shared.generated.resources.conversation_empty_reading_hint
import bookie.shared.generated.resources.conversation_empty_start
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieButton
import read.book.bookie.designsystem.component.BookieButtonStyle
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieIllustration
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing
import read.book.bookie.designsystem.foundation.bookieTextStyles
import read.book.bookie.shared.domain.conversation.ConversationReadingBook
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.presentation.conversation.contract.ConversationIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState

@Composable
internal fun ConversationEmptyContent(
    state: ConversationUiState.Success,
    onIntent: (ConversationIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val hero = state.readingCharacter
    val others = state.candidates.filterNot { it == hero }.sortedBy { it.bookId == hero?.bookId }
    val styles = bookieTextStyles()
    val start: (ConversationRecommendation) -> Unit = {
        onIntent(ConversationIntent.StartConversationWith(it.bookId, it.characterId))
    }
    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding =
            PaddingValues(
                start = BookieSpacing.Space20,
                top = BookieSpacing.Space12,
                end = BookieSpacing.Space20,
                bottom = BookieSpacing.Space12,
            ),
        verticalArrangement = Arrangement.spacedBy(BookieSpacing.Space8),
    ) {
        if (hero != null) {
            item(key = "reading-book") {
                ConversationReadingCard(hero, state.readingBook?.author, !state.isMutating) { start(hero) }
            }
        }
        if (others.isNotEmpty()) {
            item(key = "other-characters-title") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = if (hero == null) BookieSpacing.Space8 else BookieSpacing.Space16)
                        .heightIn(min = BookieSpacing.Space24),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(Res.string.conversation_empty_other_characters),
                        color = MaterialTheme.colorScheme.onBackground,
                        style = styles.headerTitle,
                    )
                    if (others.size > 3) {
                        val label =
                            if (showAll) {
                                Res.string.conversation_empty_less_characters
                            } else {
                                Res.string.conversation_empty_all_characters
                            }
                        Text(
                            stringResource(label),
                            modifier =
                                Modifier
                                    .clickable(
                                        interactionSource = null,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { showAll = !showAll },
                                    ).padding(vertical = BookieSpacing.Space8),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = styles.labelMedium,
                        )
                    }
                }
            }
            items((if (showAll) others else others.take(3)).chunked(3)) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookieSpacing.Space8)) {
                    row.forEach { character ->
                        ConversationDiscoveryCard(
                            character,
                            enabled = character.owned && !state.isMutating,
                            onClick = { start(character) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item(key = "reading-hint") {
                Text(
                    stringResource(Res.string.conversation_empty_reading_hint),
                    Modifier.padding(top = BookieSpacing.Space8),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = styles.caption,
                )
            }
        } else if (hero == null) {
            item(key = "no-characters") {
                Text(
                    stringResource(Res.string.conversation_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = styles.supportingText,
                )
            }
        }
    }
}

@Composable
private fun ConversationReadingCard(
    character: ConversationRecommendation,
    author: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val styles = bookieTextStyles()
    val accent = character.discoveryColor()
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BookieRadius.ExtraLarge))
            .background(Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, 0.30f)))),
    ) {
        Text(
            character.bookTitle,
            Modifier.align(Alignment.CenterStart).clearAndSetSemantics {},
            color = Color.White.copy(alpha = 0.12f),
            fontSize = 106.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
        )
        Box(Modifier.matchParentSize().padding(top = BookieSpacing.Space24, end = BookieSpacing.Space4)) {
            ConversationDiscoveryPortrait(
                character,
                Modifier.align(Alignment.TopEnd).fillMaxWidth(0.44f).fillMaxHeight(),
            )
        }
        Column(Modifier.fillMaxWidth(0.61f).heightIn(min = 348.dp).padding(BookieSpacing.Space20)) {
            Text(
                stringResource(Res.string.conversation_empty_reading_book),
                Modifier
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(BookieRadius.Small))
                    .padding(horizontal = BookieSpacing.Space8, vertical = BookieSpacing.Space4),
                color = Color.White,
                style = styles.tabOrBadgeLabel,
            )
            Spacer(Modifier.height(BookieSpacing.Space16))
            Text(character.bookTitle, color = Color.White, style = styles.screenTitle.copy(fontSize = 32.sp))
            author?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(BookieSpacing.Space4))
                Text(it, color = Color.White.copy(alpha = 0.8f), style = styles.caption)
            }
            Spacer(Modifier.height(BookieSpacing.Space16))
            Spacer(Modifier.weight(1f))
            character.tagline?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color.White, style = styles.headerTitle.copy(fontSize = 19.sp, lineHeight = 27.sp))
                Spacer(Modifier.height(BookieSpacing.Space16))
                Spacer(Modifier.weight(1f))
            }
            BookieButton(
                stringResource(
                    Res.string.conversation_empty_start,
                    character.name,
                    if (character.name.hasFinalConsonant()) "과" else "와",
                ),
                onClick,
                modifier = Modifier.widthIn(min = 180.dp),
                style = BookieButtonStyle.Secondary,
                enabled = enabled,
                minHeight = 48.dp,
            )
        }
    }
}

@Composable
private fun ConversationDiscoveryCard(
    character: ConversationRecommendation,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val styles = bookieTextStyles()
    Column(
        modifier
            .clip(RoundedCornerShape(BookieRadius.Small))
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(BookieSpacing.Space4),
    ) {
        ConversationDiscoveryPortrait(
            character,
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
                .clip(RoundedCornerShape(BookieRadius.Medium))
                .background(character.discoveryColor()),
        )
        Text(
            character.name,
            color = MaterialTheme.colorScheme.onBackground,
            style = styles.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(Res.string.conversation_book_title_format, character.bookTitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = styles.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConversationDiscoveryPortrait(
    character: ConversationRecommendation,
    modifier: Modifier = Modifier,
) {
    val image = rememberConversationImage(character.portraitUrl)
    val illustration = BookieIllustration.entries.firstOrNull { it.name.equals(character.characterId, ignoreCase = true) }
    val portrait = image?.let { BitmapPainter(it) } ?: illustration?.let { painterResource(it.resource) }
    Box(modifier.clipToBounds()) {
        if (portrait != null) {
            Image(
                portrait,
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .aspectRatio(portrait.intrinsicSize.width / portrait.intrinsicSize.height),
            )
        }
    }
}

private fun ConversationRecommendation.discoveryColor(): Color =
    color?.let(::conversationAccentColor)
        ?: when (bookId) {
            "demian" -> BookieAccentColors.Green
            "pride-and-prejudice" -> BookieAccentColors.Orange
            "metamorphosis" -> BookieAccentColors.Yellow
            "moby-dick" -> BookieAccentColors.Blue
            else -> BookieAccentColors.Purple
        }

private fun String.hasFinalConsonant(): Boolean = lastOrNull()?.let { it in '가'..'힣' && (it - '가') % 28 != 0 } == true

@Preview(name = "Empty Content Light", widthDp = 430, heightDp = 710, uiMode = 16)
@Preview(name = "Empty Content Dark", widthDp = 430, heightDp = 710, uiMode = 32)
@Composable
private fun ConversationEmptyContentPreview() {
    ConversationTheme(isSystemInDarkTheme()) {
        ConversationEmptyContent(
            state = conversationEmptyPreviewState(),
            onIntent = {},
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        )
    }
}

internal fun conversationEmptyPreviewState(): ConversationUiState.Success =
    ConversationUiState.Success(
        conversations = persistentListOf(),
        candidates =
            persistentListOf(
                ConversationRecommendation(
                    characterId = "demian",
                    name = "데미안",
                    bookId = "demian",
                    bookTitle = "데미안",
                    portraitUrl = null,
                    color = "#2E8463",
                    tagline = "새는 알을 깨고 나와. 너는 지금 어떤 알 속에 있니?",
                ),
                ConversationRecommendation("elizabeth", "엘리자베스", "pride-and-prejudice", "오만과 편견", null, null),
                ConversationRecommendation("gregor", "그레고르", "metamorphosis", "변신", null, null),
                ConversationRecommendation("ishmael", "이슈메일", "moby-dick", "모비 딕", null, null),
                ConversationRecommendation("sinclair", "싱클레어", "demian", "데미안", null, null),
            ),
        readingBook = ConversationReadingBook("demian", "헤르만 헤세"),
    )
