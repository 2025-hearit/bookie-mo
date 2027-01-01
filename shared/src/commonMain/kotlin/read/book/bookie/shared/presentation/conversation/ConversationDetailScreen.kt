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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_book_title_format
import bookie.shared.generated.resources.conversation_card_title
import bookie.shared.generated.resources.conversation_checking_reply
import bookie.shared.generated.resources.conversation_crisis_help
import bookie.shared.generated.resources.conversation_detail_glow_dark
import bookie.shared.generated.resources.conversation_detail_glow_light
import bookie.shared.generated.resources.conversation_empty
import bookie.shared.generated.resources.conversation_kromer_first_message
import bookie.shared.generated.resources.conversation_kromer_last_message
import bookie.shared.generated.resources.conversation_kromer_quote
import bookie.shared.generated.resources.conversation_kromer_scene
import bookie.shared.generated.resources.conversation_kromer_spoiler_limit
import bookie.shared.generated.resources.conversation_kromer_suggestion_sinclair
import bookie.shared.generated.resources.conversation_kromer_suggestion_test
import bookie.shared.generated.resources.conversation_kromer_suggestion_truth
import bookie.shared.generated.resources.conversation_kromer_user_reply
import bookie.shared.generated.resources.conversation_load_older_messages
import bookie.shared.generated.resources.conversation_message_hint
import bookie.shared.generated.resources.conversation_message_too_long
import bookie.shared.generated.resources.conversation_messages_load_error
import bookie.shared.generated.resources.conversation_older_messages_load_error
import bookie.shared.generated.resources.conversation_reply_suggestions
import bookie.shared.generated.resources.conversation_retry
import bookie.shared.generated.resources.conversation_send
import bookie.shared.generated.resources.conversation_send_clear_failure
import bookie.shared.generated.resources.conversation_send_error
import bookie.shared.generated.resources.conversation_send_forbidden
import bookie.shared.generated.resources.conversation_send_not_found
import bookie.shared.generated.resources.conversation_send_purchase_required
import bookie.shared.generated.resources.conversation_send_still_processing
import bookie.shared.generated.resources.conversation_sending
import bookie.shared.generated.resources.conversation_spoiler_dot
import bookie.shared.generated.resources.conversation_starting_sentence
import bookie.shared.generated.resources.conversation_turns_exhausted
import bookie.shared.generated.resources.conversation_turns_left
import bookie.shared.generated.resources.conversation_typing
import bookie.shared.generated.resources.gothic_a1_bold
import bookie.shared.generated.resources.reader_back
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationPhase
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.ConversationSendFailure
import read.book.bookie.shared.presentation.conversation.contract.MAX_MESSAGE_LENGTH
import read.book.bookie.shared.presentation.conversation.contract.OlderMessagesUiState
import read.book.bookie.shared.presentation.conversation.contract.PendingMessageUiState
import kotlin.time.Clock

private val MessageAccent = Color(0xFFF05A28)

@Composable
internal fun ConversationDetailScreen(
    conversation: Conversation,
    uiState: ConversationDetailUiState,
    onBack: () -> Unit,
    onIntent: (ConversationDetailIntent) -> Unit,
    showKromerSample: Boolean = false,
) {
    val darkTheme = isSystemInDarkTheme()
    val chat = uiState as? ConversationDetailUiState.Success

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
                ConversationDetailMessages(
                    conversation = conversation,
                    uiState = uiState,
                    darkTheme = darkTheme,
                    showKromerSample = showKromerSample,
                    onIntent = onIntent,
                    onSuggestion = { onIntent(ConversationDetailIntent.UpdateMessageDraft(it)) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                chat?.turnsLeft?.let { turnsLeft ->
                    Text(
                        text =
                            if (turnsLeft == 0) {
                                stringResource(Res.string.conversation_turns_exhausted)
                            } else {
                                stringResource(Res.string.conversation_turns_left, turnsLeft)
                            },
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if ((chat?.draft?.length ?: 0) > MAX_MESSAGE_LENGTH) {
                    Text(
                        text =
                            stringResource(
                                Res.string.conversation_message_too_long,
                                MAX_MESSAGE_LENGTH,
                            ),
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                ConversationComposer(
                    name = conversation.name,
                    draft = chat?.draft.orEmpty(),
                    enabled = chat != null,
                    canSend = chat?.canSend == true,
                    onDraftChange = { onIntent(ConversationDetailIntent.UpdateMessageDraft(it)) },
                    onSend = { onIntent(ConversationDetailIntent.SendMessage) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun ConversationDetailMessages(
    conversation: Conversation,
    uiState: ConversationDetailUiState,
    darkTheme: Boolean,
    showKromerSample: Boolean,
    onIntent: (ConversationDetailIntent) -> Unit,
    onSuggestion: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ConversationDetailUiState.Loading -> {
            Box(modifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.inverseSurface)
            }
        }

        ConversationDetailUiState.Error -> {
            Box(modifier.padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.conversation_messages_load_error),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = { onIntent(ConversationDetailIntent.Retry) }) {
                        Text(stringResource(Res.string.conversation_retry))
                    }
                }
            }
        }

        is ConversationDetailUiState.Success -> {
            val latestMessage = uiState.messages.firstOrNull()
            val pending = uiState.pendingSend
            if (latestMessage == null && pending == null) {
                Box(modifier, contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.conversation_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                return
            }

            val listState = rememberLazyListState()
            LaunchedEffect(pending?.clientMessageId) {
                if (pending != null) listState.scrollToItem(0)
            }

            LazyColumn(
                modifier = modifier,
                state = listState,
                reverseLayout = true,
                verticalArrangement = if (showKromerSample) Arrangement.Top else Arrangement.Bottom,
                contentPadding =
                    PaddingValues(
                        start = 20.dp,
                        top = 18.dp,
                        end = 20.dp,
                        bottom = 16.dp,
                    ),
            ) {
                if (pending == null && latestMessage != null && !latestMessage.fromUser && latestMessage.suggestions.isNotEmpty()) {
                    item(key = "suggestions") {
                        ConversationReplySuggestions(
                            latestMessage.suggestions,
                            darkTheme,
                            onSuggestion,
                        )
                    }
                }
                if (showKromerSample) {
                    item {
                        ConversationTypingIndicator(Modifier.padding(start = 40.dp))
                    }
                }
                if (pending != null) {
                    item(key = "pending-send") {
                        ConversationPendingMessage(
                            pending,
                            conversation,
                            darkTheme,
                            onRetry = { onIntent(ConversationDetailIntent.RetrySend) },
                            onClearFailure = { onIntent(ConversationDetailIntent.ClearFailedSend) },
                        )
                    }
                }
                items(uiState.messages, key = { "message:${it.id}" }) { message ->
                    ConversationHistoryMessage(
                        message,
                        conversation,
                        darkTheme,
                        rounded =
                            pending == null && message.id == latestMessage?.id,
                    )
                }
                if (uiState.olderMessages != OlderMessagesUiState.EXHAUSTED) {
                    item(key = "older-messages") {
                        ConversationOlderMessages(uiState.olderMessages) {
                            onIntent(
                                ConversationDetailIntent.LoadOlderMessages,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationHistoryMessage(
    message: ConversationMessage,
    conversation: Conversation,
    darkTheme: Boolean,
    rounded: Boolean,
) {
    Column {
        message.quote?.let { quote ->
            ConversationQuote(quote, darkTheme, Modifier.padding(bottom = 24.dp))
        }
        ConversationMessageBubble(message.text, conversation, message.fromUser, darkTheme, rounded)
        message.card?.let { card ->
            Column(
                Modifier
                    .padding(start = 40.dp, bottom = 10.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(Res.string.conversation_card_title),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(card.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (message.crisis) {
            Text(
                text = stringResource(Res.string.conversation_crisis_help),
                modifier = Modifier.padding(start = 40.dp, bottom = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ConversationPendingMessage(
    pending: PendingMessageUiState,
    conversation: Conversation,
    darkTheme: Boolean,
    onRetry: () -> Unit,
    onClearFailure: () -> Unit,
) {
    Column {
        ConversationHistoryMessage(
            pending.userMessage,
            conversation,
            darkTheme,
            rounded = pending.reply == null,
        )
        pending.reply?.let {
            ConversationHistoryMessage(
                it,
                conversation,
                darkTheme,
                rounded = true,
            )
        }
        val failure = pending.failure
        if (failure != null) {
            val label =
                when (failure) {
                    ConversationSendFailure.PURCHASE_REQUIRED -> Res.string.conversation_send_purchase_required
                    ConversationSendFailure.FORBIDDEN -> Res.string.conversation_send_forbidden
                    ConversationSendFailure.NOT_FOUND -> Res.string.conversation_send_not_found
                    ConversationSendFailure.STILL_PROCESSING -> Res.string.conversation_send_still_processing
                    ConversationSendFailure.NO_TURNS_LEFT -> Res.string.conversation_turns_exhausted
                    ConversationSendFailure.OTHER -> Res.string.conversation_send_error
                }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(label),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                Row {
                    TextButton(onClick = onClearFailure) { Text(stringResource(Res.string.conversation_send_clear_failure)) }
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.conversation_retry)) }
                }
            }
        } else if (pending.reply == null) {
            val label =
                when (pending.phase) {
                    ConversationPhase.THINKING -> Res.string.conversation_typing
                    ConversationPhase.CHECKING -> Res.string.conversation_checking_reply
                    null -> Res.string.conversation_sending
                }
            Row(
                Modifier.padding(start = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ConversationTypingIndicator()
                Text(
                    stringResource(label),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ConversationOlderMessages(
    state: OlderMessagesUiState,
    onLoad: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (state) {
            OlderMessagesUiState.AVAILABLE -> {
                TextButton(onClick = onLoad) { Text(stringResource(Res.string.conversation_load_older_messages)) }
            }

            OlderMessagesUiState.LOADING -> {
                CircularProgressIndicator(
                    Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                )
            }

            OlderMessagesUiState.ERROR -> {
                Text(
                    text = stringResource(Res.string.conversation_older_messages_load_error),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onLoad) { Text(stringResource(Res.string.conversation_retry)) }
            }

            OlderMessagesUiState.EXHAUSTED -> {}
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
    quote: String,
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
            text = quote,
            color = colors.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp,
        )
    }
}

@Composable
private fun ConversationMessageBubble(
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
                    .widthIn(max = 276.dp)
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
    suggestions: ImmutableList<String>,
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
            suggestions.forEach { suggestion ->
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
    enabled: Boolean,
    canSend: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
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
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            textStyle = inputStyle,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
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
                    .clip(CircleShape)
                    .background(if (canSend) MessageAccent else colors.outlineVariant)
                    .clickable(enabled = canSend, role = Role.Button, onClick = onSend)
                    .semantics { contentDescription = sendLabel },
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
        uiState =
            ConversationDetailUiState.Success(
                messages =
                    persistentListOf(
                        ConversationMessage(
                            id = "3",
                            text = stringResource(Res.string.conversation_kromer_last_message),
                            fromUser = false,
                            suggestions =
                                persistentListOf(
                                    stringResource(Res.string.conversation_kromer_suggestion_truth),
                                    stringResource(Res.string.conversation_kromer_suggestion_test),
                                    stringResource(Res.string.conversation_kromer_suggestion_sinclair),
                                ),
                        ),
                        ConversationMessage(
                            id = "2",
                            text = stringResource(Res.string.conversation_kromer_user_reply),
                            fromUser = true,
                        ),
                        ConversationMessage(
                            id = "1",
                            text = stringResource(Res.string.conversation_kromer_first_message),
                            fromUser = false,
                            quote = stringResource(Res.string.conversation_kromer_quote),
                        ),
                    ),
                olderMessages = OlderMessagesUiState.EXHAUSTED,
            ),
        onIntent = {},
        showKromerSample = true,
    )
}
