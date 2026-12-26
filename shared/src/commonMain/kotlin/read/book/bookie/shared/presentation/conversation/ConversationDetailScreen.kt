package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_book_title_format
import bookie.shared.generated.resources.conversation_detail_glow_dark
import bookie.shared.generated.resources.conversation_detail_glow_light
import bookie.shared.generated.resources.conversation_kromer_first_message
import bookie.shared.generated.resources.conversation_kromer_last_message
import bookie.shared.generated.resources.conversation_kromer_quote
import bookie.shared.generated.resources.conversation_kromer_scene
import bookie.shared.generated.resources.conversation_kromer_spoiler_limit
import bookie.shared.generated.resources.conversation_kromer_suggestion_sinclair
import bookie.shared.generated.resources.conversation_kromer_suggestion_test
import bookie.shared.generated.resources.conversation_kromer_suggestion_truth
import bookie.shared.generated.resources.conversation_kromer_user_reply
import bookie.shared.generated.resources.conversation_message_hint
import bookie.shared.generated.resources.conversation_reply_suggestions
import bookie.shared.generated.resources.conversation_send
import bookie.shared.generated.resources.conversation_spoiler_dot
import bookie.shared.generated.resources.conversation_starting_sentence
import bookie.shared.generated.resources.gothic_a1_bold
import bookie.shared.generated.resources.reader_back
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import kotlin.time.Clock

private val MessageAccent = Color(0xFFF05A28)

private data class SampleMessage(
    val text: StringResource,
    val fromUser: Boolean = false,
)

private val KromerMessages: ImmutableList<SampleMessage> =
    persistentListOf(
        SampleMessage(Res.string.conversation_kromer_first_message),
        SampleMessage(Res.string.conversation_kromer_user_reply, fromUser = true),
        SampleMessage(Res.string.conversation_kromer_last_message),
    )

private val KromerSuggestions: ImmutableList<StringResource> =
    persistentListOf(
        Res.string.conversation_kromer_suggestion_truth,
        Res.string.conversation_kromer_suggestion_test,
        Res.string.conversation_kromer_suggestion_sinclair,
    )

@Composable
internal fun ConversationDetailScreen(
    conversation: Conversation,
    onBack: () -> Unit,
    showKromerSample: Boolean = false,
) {
    val darkTheme = isSystemInDarkTheme()
    var draft by rememberSaveable(conversation.id) { mutableStateOf("") }

    ConversationTheme(darkTheme) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            ConversationArtwork(
                resource = if (darkTheme) Res.drawable.conversation_detail_glow_dark else Res.drawable.conversation_detail_glow_light,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 120.dp, y = (-180).dp)
                        .wrapContentSize(Alignment.TopEnd, unbounded = true)
                        .size(500.dp, 440.dp),
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.union(
                            WindowInsets(
                                top = 50.dp,
                                bottom = 30.dp,
                            ),
                        ),
                    ),
            ) {
                ConversationDetailHeader(conversation, showKromerSample, darkTheme, onBack)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding =
                        PaddingValues(
                            start = 20.dp,
                            top = 18.dp,
                            end = 20.dp,
                            bottom = 16.dp,
                        ),
                ) {
                    if (showKromerSample) {
                        item {
                            ConversationQuote(darkTheme, Modifier.padding(bottom = 24.dp))
                        }
                        itemsIndexed(KromerMessages) { index, message ->
                            ConversationMessage(
                                text = stringResource(message.text),
                                conversation = conversation,
                                fromUser = message.fromUser,
                                darkTheme = darkTheme,
                                rounded = index == KromerMessages.lastIndex,
                            )
                        }
                        item {
                            ConversationTypingIndicator(Modifier.padding(start = 40.dp))
                        }
                        item {
                            ConversationReplySuggestions(darkTheme, onSelect = { draft = it })
                        }
                    } else if (conversation.lastMessage != null) {
                        item {
                            ConversationMessage(
                                text = conversation.lastMessage.text,
                                conversation = conversation,
                                fromUser = conversation.lastMessage.fromUser,
                                darkTheme = darkTheme,
                                rounded = true,
                            )
                        }
                    }
                }
                ConversationComposer(
                    name = conversation.name,
                    draft = draft,
                    onDraftChange = { draft = it },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun ConversationDetailHeader(
    conversation: Conversation,
    showKromerSample: Boolean,
    darkTheme: Boolean,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val backLabel = stringResource(Res.string.reader_back)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) {
            ConversationArrow("←", colors.onBackground)
        }
        ConversationAvatar(conversation.character, size = 44.dp, name = conversation.name)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = conversation.name,
                color = colors.onBackground,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    stringResource(
                        if (showKromerSample) Res.string.conversation_kromer_scene else Res.string.conversation_book_title_format,
                        conversation.bookTitle,
                    ),
                color = colors.outline,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showKromerSample) {
            Row(
                modifier =
                    Modifier
                        .background(Color(0x264FB07F), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ConversationArtwork(Res.drawable.conversation_spoiler_dot, Modifier.size(8.dp))
                Text(
                    text = stringResource(Res.string.conversation_kromer_spoiler_limit),
                    color = if (darkTheme) Color(0xFF7FD3A6) else Color(0xFF2E8A5C),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun ConversationQuote(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .then(
                    if (darkTheme) {
                        Modifier
                    } else {
                        Modifier.shadow(
                            4.dp,
                            shape,
                            spotColor = Color.Black.copy(alpha = 0.2f),
                        )
                    },
                ).background(colors.surface, shape)
                .border(1.dp, colors.outlineVariant, shape)
                .drawBehind {
                    drawRoundRect(
                        color = MessageAccent,
                        topLeft = Offset(18.dp.toPx(), 20.dp.toPx()),
                        size = Size(3.dp.toPx(), 56.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }.padding(start = 34.dp, top = 16.dp, end = 20.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(Res.string.conversation_starting_sentence),
            color = MessageAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp,
        )
        Text(
            text = stringResource(Res.string.conversation_kromer_quote),
            color = colors.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp,
        )
    }
}

@Composable
private fun ConversationMessage(
    text: String,
    conversation: Conversation,
    fromUser: Boolean,
    darkTheme: Boolean,
    rounded: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val shape =
        if (rounded) {
            RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 12.dp,
                bottomEnd = 12.dp,
                bottomStart = 12.dp,
            )
        } else {
            RoundedCornerShape(4.dp)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = if (fromUser) 40.dp else 0.dp, bottom = 10.dp),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.spacedBy(8.dp),
    ) {
        if (!fromUser) {
            ConversationAvatar(conversation.character, size = 32.dp, name = conversation.name)
        }
        Text(
            text = text,
            modifier =
                Modifier
                    .widthIn(276.dp)
                    .background(if (fromUser) colors.inverseSurface else colors.surface, shape)
                    .then(
                        if (fromUser || darkTheme) {
                            Modifier
                        } else {
                            Modifier.border(
                                1.dp,
                                colors.outlineVariant,
                                shape,
                            )
                        },
                    ).padding(start = 18.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
            color = if (fromUser) colors.inverseOnSurface else colors.onBackground,
            fontSize = 15.sp,
            lineHeight = 23.sp,
        )
    }
}

@Composable
private fun ConversationTypingIndicator(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(
        modifier
            .size(64.dp, 36.dp)
            .background(colors.surface, RoundedCornerShape(10.dp)),
    ) {
        repeat(3) { index ->
            drawCircle(
                color = colors.outline,
                radius = 3.dp.toPx(),
                center = Offset((19 + index * 12).dp.toPx(), center.y),
            )
        }
    }
}

@Composable
private fun ConversationReplySuggestions(
    darkTheme: Boolean,
    onSelect: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(Res.string.conversation_reply_suggestions),
            modifier = Modifier.padding(start = 4.dp),
            color = colors.outline,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KromerSuggestions.forEach { resource ->
                val suggestion = stringResource(resource)
                Text(
                    text = suggestion,
                    modifier =
                        Modifier
                            .clip(shape)
                            .background(colors.surface)
                            .then(
                                if (darkTheme) {
                                    Modifier
                                } else {
                                    Modifier.border(
                                        1.dp,
                                        colors.outlineVariant,
                                        shape,
                                    )
                                },
                            ).clickable(role = Role.Button) { onSelect(suggestion) }
                            .heightIn(min = 38.dp)
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
private fun ConversationComposer(
    name: String,
    draft: String,
    onDraftChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val hint = stringResource(Res.string.conversation_message_hint, name)
    val sendLabel = stringResource(Res.string.conversation_send)
    val inputStyle =
        MaterialTheme.typography.bodyLarge.copy(
            color = colors.onBackground,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(colors.surface, shape)
                .border(1.dp, colors.outlineVariant, shape)
                .padding(start = 21.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            textStyle = inputStyle,
            singleLine = true,
            cursorBrush = SolidColor(colors.onBackground),
            decorationBox = { input ->
                Box {
                    if (draft.isEmpty()) {
                        Text(
                            hint,
                            Modifier.clearAndSetSemantics {},
                            style = inputStyle,
                            color = colors.outline,
                        )
                    }
                    input()
                }
            },
        )
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .background(MessageAccent, CircleShape)
                    .semantics {
                        contentDescription = sendLabel
                        role = Role.Button
                        disabled()
                    },
            contentAlignment = Alignment.Center,
        ) {
            ConversationArrow("↑", Color(0xFFFFF6EC))
        }
    }
}

@Composable
private fun ConversationArrow(
    arrow: String,
    color: Color,
) {
    Text(
        text = arrow,
        modifier = Modifier.clearAndSetSemantics {},
        color = color,
        fontFamily = FontFamily(Font(Res.font.gothic_a1_bold, FontWeight.Bold)),
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )
}

@Preview(name = "Light", widthDp = 430, heightDp = 932, uiMode = 16)
@Preview(name = "Dark", widthDp = 430, heightDp = 932, uiMode = 32)
@Composable
private fun ConversationDetailPreview() {
    ConversationDetailScreen(
        conversation =
            Conversation(
                id = "preview-kromer",
                character = ConversationCharacter.KROMER,
                name = "크로머",
                bookId = "demian",
                bookTitle = "데미안",
                lastMessage = null,
                updatedAt = Clock.System.now(),
            ),
        onBack = {},
        showKromerSample = true,
    )
}
