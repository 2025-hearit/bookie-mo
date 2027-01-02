package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_book_title_format
import bookie.shared.generated.resources.conversation_days_ago
import bookie.shared.generated.resources.conversation_delete
import bookie.shared.generated.resources.conversation_delete_cancel
import bookie.shared.generated.resources.conversation_delete_description
import bookie.shared.generated.resources.conversation_delete_title
import bookie.shared.generated.resources.conversation_description
import bookie.shared.generated.resources.conversation_empty_description
import bookie.shared.generated.resources.conversation_filter_all
import bookie.shared.generated.resources.conversation_hours_ago
import bookie.shared.generated.resources.conversation_just_now
import bookie.shared.generated.resources.conversation_load_error
import bookie.shared.generated.resources.conversation_load_error_description
import bookie.shared.generated.resources.conversation_minutes_ago
import bookie.shared.generated.resources.conversation_retry
import bookie.shared.generated.resources.conversation_title
import bookie.shared.generated.resources.conversation_unread_messages
import bookie.shared.generated.resources.conversation_weeks_ago
import bookie.shared.generated.resources.conversation_yesterday
import bookie.shared.generated.resources.gothic_a1_bold
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieIcon
import read.book.bookie.designsystem.generated.resources.pretendard_bold
import read.book.bookie.designsystem.generated.resources.pretendard_extra_bold
import read.book.bookie.designsystem.generated.resources.pretendard_medium
import read.book.bookie.designsystem.generated.resources.pretendard_regular
import read.book.bookie.designsystem.generated.resources.pretendard_semi_bold
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessagePreview
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.presentation.conversation.contract.ConversationIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationUiState
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import read.book.bookie.designsystem.generated.resources.Res as DesignSystemRes

private val LightConversationColors =
    lightColorScheme(
        background = Color(0xFFF2F3F5),
        onBackground = Color(0xFF292E36),
        surface = Color(0xFFFAFBFC),
        onSurface = Color(0xFF292E36),
        onSurfaceVariant = Color(0xFF5E6775),
        outline = Color(0xFF8C99AD),
        outlineVariant = Color(0xFFC8CED7),
        inverseSurface = Color(0xFF43536B),
        inverseOnSurface = Color.White,
    )

private val DarkConversationColors =
    darkColorScheme(
        background = Color(0xFF171A1F),
        onBackground = Color(0xFFEDF0F4),
        surface = Color(0xFF22272F),
        onSurface = Color(0xFFEDF0F4),
        onSurfaceVariant = Color(0xFFAAB2BE),
        outline = Color(0xFF8C99AD),
        outlineVariant = Color(0xFF3A414C),
        inverseSurface = Color(0xFFC2CBD8),
        inverseOnSurface = Color(0xFF242B35),
    )

@Composable
internal fun ConversationTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val pretendard =
        FontFamily(
            Font(DesignSystemRes.font.pretendard_regular, FontWeight.Normal),
            Font(DesignSystemRes.font.pretendard_medium, FontWeight.Medium),
            Font(DesignSystemRes.font.pretendard_semi_bold, FontWeight.SemiBold),
            Font(DesignSystemRes.font.pretendard_bold, FontWeight.Bold),
            Font(DesignSystemRes.font.pretendard_extra_bold, FontWeight.ExtraBold),
        )
    MaterialTheme(
        colorScheme = if (darkTheme) DarkConversationColors else LightConversationColors,
        typography =
            MaterialTheme.typography.copy(
                bodyLarge =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = pretendard,
                        letterSpacing = 0.sp,
                    ),
            ),
        content = content,
    )
}

@Composable
internal fun ConversationScreen(
    uiState: ConversationUiState,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onSentences: () -> Unit,
    onIntent: (ConversationIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val darkTheme = isSystemInDarkTheme()
    ConversationTheme(darkTheme) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .safeDrawingPadding(),
            ) {
                ConversationHeader(darkTheme)
                ConversationListHeading(empty = uiState is ConversationUiState.Success && uiState.conversations.isEmpty())
                when (uiState) {
                    ConversationUiState.Loading -> {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.inverseSurface)
                        }
                    }

                    is ConversationUiState.Success -> {
                        if (uiState.conversations.isEmpty()) {
                            ConversationEmptyContent(uiState, onIntent, Modifier.weight(1f))
                        } else {
                            ConversationList(
                                state = uiState,
                                darkTheme = darkTheme,
                                onIntent = onIntent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    ConversationUiState.Error -> {
                        ConversationListError(
                            onRetry = { onIntent(ConversationIntent.Retry) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
                ConversationTabBar(
                    onHome = onHome,
                    onLibrary = onLibrary,
                    onSentences = onSentences,
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 64.dp),
            )
        }
    }
}

@Preview(name = "Light", widthDp = 430, heightDp = 932, uiMode = 16)
@Preview(name = "Dark", widthDp = 430, heightDp = 932, uiMode = 32)
@Composable
private fun ConversationScreenPreview() {
    val now = Clock.System.now()
    val conversations =
        persistentListOf(
            Conversation(
                id = "preview-1",
                character = ConversationCharacter.DEMIAN,
                name = "데미안",
                bookId = "demian",
                bookTitle = "데미안",
                lastMessage = ConversationMessagePreview("“두려움을 이용하는 사람은…”", fromUser = false),
                updatedAt = now - 2.minutes,
                unreadCount = 2,
            ),
            Conversation(
                id = "preview-2",
                character = ConversationCharacter.ELIZABETH,
                name = "엘리자베스",
                bookId = "pride-and-prejudice",
                bookTitle = "오만과 편견",
                lastMessage = ConversationMessagePreview("“첫인상이 다 틀린 건 아니잖아요?”", fromUser = false),
                updatedAt = now - 1.days,
            ),
        )
    ConversationScreen(
        uiState =
            ConversationUiState.Success(
                conversations,
                candidates =
                    persistentListOf(
                        ConversationRecommendation("creature", "피조물", "frankenstein", "프랑켄슈타인", null, null),
                    ),
            ),
        onHome = {},
        onLibrary = {},
        onSentences = {},
        onIntent = {},
    )
}

@Preview(name = "Empty List Light", widthDp = 430, heightDp = 932, uiMode = 16)
@Preview(name = "Empty List Dark", widthDp = 430, heightDp = 932, uiMode = 32)
@Composable
private fun ConversationEmptyListPreview() {
    ConversationScreen(
        uiState = conversationEmptyPreviewState(),
        onHome = {},
        onLibrary = {},
        onSentences = {},
        onIntent = {},
    )
}

@Preview(name = "List error Light", widthDp = 430, heightDp = 932, uiMode = 16)
@Preview(name = "List error Dark", widthDp = 430, heightDp = 932, uiMode = 32)
@Composable
private fun ConversationListErrorPreview() {
    ConversationScreen(ConversationUiState.Error, onHome = {}, onLibrary = {}, onSentences = {}, onIntent = {})
}

@Composable
private fun ConversationListHeading(empty: Boolean) {
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 8.dp)) {
        Text(
            text = stringResource(Res.string.conversation_title),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 32.sp,
            letterSpacing = (-0.81).sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(if (empty) Res.string.conversation_empty_description else Res.string.conversation_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun ConversationListError(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(64.dp).background(colors.surface, CircleShape).border(1.dp, colors.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BookieIcon(BookieIcon.Close, null, Modifier.size(26.dp), tint = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(26.dp))
            Text(
                stringResource(Res.string.conversation_load_error),
                color = colors.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.conversation_load_error_description),
                color = colors.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.width(160.dp).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface),
            ) {
                Text(
                    stringResource(Res.string.conversation_retry),
                    color = colors.onBackground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ConversationList(
    state: ConversationUiState.Success,
    darkTheme: Boolean,
    onIntent: (ConversationIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val conversations = state.conversations
    var selectedBook by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val books = remember(conversations) { conversations.distinctBy(Conversation::bookId).toImmutableList() }
    val activeBook = selectedBook?.takeIf { id -> books.any { it.bookId == id } }
    LaunchedEffect(activeBook) { selectedBook = activeBook }
    val visibleConversations =
        remember(conversations, activeBook) {
            if (activeBook == null) conversations else conversations.filter { it.bookId == activeBook }.toImmutableList()
        }

    Column(modifier.fillMaxWidth()) {
        if (books.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.selectableGroup(),
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    ConversationFilter(stringResource(Res.string.conversation_filter_all), activeBook == null) {
                        selectedBook = null
                    }
                }
                items(books, key = { it.bookId }) { book ->
                    ConversationFilter(book.bookTitle, activeBook == book.bookId) { selectedBook = book.bookId }
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            itemsIndexed(visibleConversations, key = { _, conversation -> conversation.id }) { index, conversation ->
                ConversationRow(
                    conversation = conversation,
                    darkTheme = darkTheme,
                    onClick = { onIntent(ConversationIntent.SelectConversation(conversation.id)) },
                    onDelete =
                        if (state.isMutating) {
                            null
                        } else {
                            { deleteId = conversation.id }
                        },
                )
                if (index < visibleConversations.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
        state.recommendation?.let { recommendation ->
            ConversationRecommendationBanner(
                character = recommendation,
                enabled = !state.isMutating,
                onStart = { onIntent(ConversationIntent.StartRecommendedConversation) },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
            )
        }
    }
    val pendingDelete = conversations.firstOrNull { it.id == deleteId }
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text(stringResource(Res.string.conversation_delete_title)) },
            text = { Text(stringResource(Res.string.conversation_delete_description, pendingDelete.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteId = null
                        onIntent(ConversationIntent.DeleteConversation(pendingDelete.id))
                    },
                    enabled = !state.isMutating,
                ) {
                    Text(stringResource(Res.string.conversation_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) {
                    Text(stringResource(Res.string.conversation_delete_cancel), color = MaterialTheme.colorScheme.onSurface)
                }
            },
        )
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    darkTheme: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 85.dp)
                .combinedClickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onDelete,
                    onLongClickLabel = stringResource(Res.string.conversation_delete),
                ).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConversationAvatar(
            character = conversation.character,
            name = conversation.name,
            avatarUrl = conversation.avatarUrl,
            shape = RoundedCornerShape(12.dp),
            darkTheme = darkTheme,
            showFallback = !conversation.avatarUrl.isNullOrBlank(),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = conversation.name,
                    modifier = Modifier.alignByBaseline(),
                    color = colors.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            Res.string.conversation_book_title_format,
                            conversation.bookTitle,
                        ),
                    modifier = Modifier.alignByBaseline().weight(1f, fill = false),
                    color = colors.outline,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (conversation.lastMessage != null) {
                Text(
                    text = conversation.lastMessage.text,
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(
            modifier = Modifier.widthIn(min = 44.dp).padding(top = 2.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                text = conversationActivityLabel(conversation.lastMessage?.at ?: conversation.updatedAt),
                color = colors.outline,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 14.sp,
                maxLines = 1,
            )
            if (conversation.unreadCount > 0) {
                val unreadDescription =
                    stringResource(
                        Res.string.conversation_unread_messages,
                        conversation.unreadCount,
                    )
                Badge(
                    modifier =
                        Modifier
                            .height(22.dp)
                            .widthIn(min = 22.dp)
                            .clearAndSetSemantics {
                                contentDescription = unreadDescription
                            },
                    containerColor = Color(0xFFF05A28),
                    contentColor = Color(0xFFFFF6EC),
                ) {
                    Text(
                        text = conversation.unreadCount.toString(),
                        fontFamily = FontFamily(Font(Res.font.gothic_a1_bold, FontWeight.Bold)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 15.sp,
                    )
                }
            } else {
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun conversationActivityLabel(updatedAt: Instant): String {
    val elapsed = Clock.System.now() - updatedAt
    return when {
        elapsed.inWholeDays >= 7 -> {
            stringResource(Res.string.conversation_weeks_ago, elapsed.inWholeDays / 7)
        }

        elapsed.inWholeDays == 1L -> {
            stringResource(Res.string.conversation_yesterday)
        }

        elapsed.inWholeDays >= 2 -> {
            stringResource(
                Res.string.conversation_days_ago,
                elapsed.inWholeDays,
            )
        }

        elapsed.inWholeHours >= 1 -> {
            stringResource(
                Res.string.conversation_hours_ago,
                elapsed.inWholeHours,
            )
        }

        elapsed.inWholeMinutes >= 1 -> {
            stringResource(
                Res.string.conversation_minutes_ago,
                elapsed.inWholeMinutes,
            )
        }

        else -> {
            stringResource(Res.string.conversation_just_now)
        }
    }
}
