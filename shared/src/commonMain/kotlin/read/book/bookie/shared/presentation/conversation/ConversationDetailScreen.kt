package read.book.bookie.shared.presentation.conversation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.conversation_card_title
import bookie.shared.generated.resources.conversation_checking_reply
import bookie.shared.generated.resources.conversation_crisis_help
import bookie.shared.generated.resources.conversation_detail_send
import bookie.shared.generated.resources.conversation_first_chat_prompt
import bookie.shared.generated.resources.conversation_first_chat_spoiler
import bookie.shared.generated.resources.conversation_first_chat_suggestion_name
import bookie.shared.generated.resources.conversation_first_chat_suggestion_place
import bookie.shared.generated.resources.conversation_first_chat_suggestion_reason
import bookie.shared.generated.resources.conversation_first_chat_suggestions
import bookie.shared.generated.resources.conversation_first_chat_title
import bookie.shared.generated.resources.conversation_kromer_first_message
import bookie.shared.generated.resources.conversation_kromer_last_message
import bookie.shared.generated.resources.conversation_kromer_quote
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
import bookie.shared.generated.resources.conversation_starting_sentence
import bookie.shared.generated.resources.conversation_turns_exhausted
import bookie.shared.generated.resources.conversation_turns_left
import bookie.shared.generated.resources.conversation_typing
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import read.book.bookie.designsystem.component.BookieAvatar
import read.book.bookie.designsystem.foundation.BookieAccentColors
import read.book.bookie.designsystem.foundation.BookieRadius
import read.book.bookie.designsystem.foundation.BookieSpacing
import read.book.bookie.designsystem.foundation.bookieTextStyles
import read.book.bookie.shared.domain.conversation.Conversation
import read.book.bookie.shared.domain.conversation.ConversationChapter
import read.book.bookie.shared.domain.conversation.ConversationCharacter
import read.book.bookie.shared.domain.conversation.ConversationMessage
import read.book.bookie.shared.domain.conversation.ConversationPhase
import read.book.bookie.shared.domain.conversation.ConversationRecommendation
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailIntent
import read.book.bookie.shared.presentation.conversation.contract.ConversationDetailUiState
import read.book.bookie.shared.presentation.conversation.contract.ConversationSendFailure
import read.book.bookie.shared.presentation.conversation.contract.MAX_MESSAGE_LENGTH
import read.book.bookie.shared.presentation.conversation.contract.OlderMessagesUiState
import read.book.bookie.shared.presentation.conversation.contract.PendingMessageUiState
import kotlin.time.Clock

@Composable
internal fun ConversationDetailScreen(
    conversation: Conversation,
    uiState: ConversationDetailUiState,
    onBack: () -> Unit,
    onIntent: (ConversationDetailIntent) -> Unit,
    characterArtwork: ConversationRecommendation? = null,
) {
    val darkTheme = isSystemInDarkTheme()
    val chat = uiState as? ConversationDetailUiState.Success
    val firstChat = chat?.isFirstChat(conversation.greetingId) == true

    ConversationTheme(darkTheme) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                        .union(WindowInsets(bottom = 36.dp)),
                ),
        ) {
            val availableHeight = maxHeight
            Column(Modifier.fillMaxSize()) {
                ConversationDetailHeader(
                    conversation,
                    characterArtwork,
                    compact = availableHeight < 420.dp,
                    showBackRipple = !firstChat,
                    onBack = onBack,
                )
                ConversationDetailMessages(
                    conversation = conversation,
                    uiState = uiState,
                    firstChat = firstChat,
                    darkTheme = darkTheme,
                    onIntent = onIntent,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                if (availableHeight >= 300.dp && chat != null && firstChat && chat.turnsLeft != 0) {
                    ConversationReplySuggestions(
                        label = Res.string.conversation_first_chat_suggestions,
                        suggestions =
                            persistentListOf(
                                stringResource(Res.string.conversation_first_chat_suggestion_name),
                                stringResource(Res.string.conversation_first_chat_suggestion_place),
                                stringResource(Res.string.conversation_first_chat_suggestion_reason),
                            ),
                        canSelect = chat::canSendMessage,
                        onSelect = { onIntent(ConversationDetailIntent.SendSuggestion(it)) },
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                        indication = null,
                    )
                }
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
    firstChat: Boolean,
    darkTheme: Boolean,
    onIntent: (ConversationDetailIntent) -> Unit,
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
            if (firstChat) {
                ConversationFirstChat(conversation, modifier)
                return
            }

            val pending = uiState.pendingSend
            val latestReply = uiState.messages.firstOrNull { !it.fromUser }
            val avatarImage = rememberConversationImage(conversation.avatarUrl)
            val listState = rememberLazyListState()
            LaunchedEffect(pending?.clientMessageId) {
                if (pending != null) listState.scrollToItem(0)
            }

            LazyColumn(
                modifier = modifier,
                state = listState,
                reverseLayout = true,
                verticalArrangement = Arrangement.Top,
                contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 16.dp),
            ) {
                if (latestReply != null && latestReply.suggestions.isNotEmpty()) {
                    item(key = "suggestions") {
                        ConversationReplySuggestions(
                            label = Res.string.conversation_reply_suggestions,
                            suggestions = latestReply.suggestions,
                            canSelect = uiState::canSendMessage,
                            onSelect = { onIntent(ConversationDetailIntent.SendSuggestion(it)) },
                            modifier = Modifier.widthIn(max = 280.dp).padding(top = 8.dp),
                        )
                    }
                }
                if (pending != null) {
                    item(key = "pending-send") {
                        ConversationPendingMessage(
                            pending,
                            conversation,
                            darkTheme,
                            avatarImage,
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
                        avatarImage,
                    )
                }
                if (uiState.olderMessages != OlderMessagesUiState.EXHAUSTED) {
                    item(key = "older-messages") {
                        ConversationOlderMessages(uiState.olderMessages) { onIntent(ConversationDetailIntent.LoadOlderMessages) }
                    }
                } else if (conversation.originQuote != null) {
                    item(key = "origin-quote") {
                        ConversationQuote(conversation.originQuote, Modifier.padding(bottom = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationFirstChat(
    conversation: Conversation,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val lastLetter = conversation.name.lastOrNull()
    val hasFinalConsonant = lastLetter != null && lastLetter in '가'..'힣' && (lastLetter - '가') % 28 != 0
    Column(modifier.padding(horizontal = 20.dp)) {
        conversation.originQuote?.let { ConversationQuote(it, Modifier.padding(top = 18.dp)) }
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 36.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.conversation_first_chat_title, conversation.name, if (hasFinalConsonant) "과" else "와"),
                    color = colors.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp,
                    textAlign = TextAlign.Center,
                )
                val prompt = stringResource(Res.string.conversation_first_chat_prompt)
                val spoiler =
                    conversation.knowsUntil?.let {
                        stringResource(
                            Res.string.conversation_first_chat_spoiler,
                            conversation.name,
                            if (hasFinalConsonant) "은" else "는",
                            it.number,
                        )
                    }
                Text(
                    text = listOfNotNull(spoiler, prompt).joinToString("\n"),
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ConversationHistoryMessage(
    message: ConversationMessage,
    conversation: Conversation,
    darkTheme: Boolean,
    avatarImage: ImageBitmap?,
) {
    Column {
        message.quote?.takeUnless { it == conversation.originQuote }?.let { quote ->
            ConversationQuote(quote, Modifier.padding(bottom = 12.dp))
        }
        ConversationMessageBubble(message.text, conversation, message.fromUser, darkTheme, avatarImage)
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
    avatarImage: ImageBitmap?,
    onRetry: () -> Unit,
    onClearFailure: () -> Unit,
) {
    Column {
        ConversationHistoryMessage(
            pending.userMessage,
            conversation,
            darkTheme,
            avatarImage,
        )
        pending.reply?.let {
            ConversationHistoryMessage(
                it,
                conversation,
                darkTheme,
                avatarImage,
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
            ConversationTypingIndicator(conversation, darkTheme, avatarImage, stringResource(label))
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
private fun ConversationQuote(
    quote: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(BookieRadius.Medium)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.surface, shape)
                .border(1.dp, colors.outlineVariant, shape)
                .drawBehind {
                    val verticalInset = 16.dp.toPx()
                    drawRoundRect(
                        color = BookieAccentColors.Orange,
                        topLeft = Offset(16.dp.toPx(), verticalInset),
                        size = Size(2.dp.toPx(), (size.height - 2 * verticalInset).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(1.dp.toPx()),
                    )
                }.padding(start = 32.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = stringResource(Res.string.conversation_starting_sentence),
            color = BookieAccentColors.Orange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp,
        )
        Text(
            text = quote,
            color = colors.onBackground,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        )
    }
}

@Composable
private fun ConversationMessageBubble(
    text: String,
    conversation: Conversation,
    fromUser: Boolean,
    darkTheme: Boolean,
    avatarImage: ImageBitmap?,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = if (fromUser) 48.dp else 0.dp, bottom = 12.dp),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!fromUser) {
            ConversationDetailAvatar(conversation, darkTheme, avatarImage)
        }
        Text(
            text = text,
            modifier =
                Modifier
                    .widthIn(max = 276.dp)
                    .background(if (fromUser) colors.inverseSurface else colors.surface, shape)
                    .then(if (fromUser) Modifier else Modifier.border(1.dp, colors.outlineVariant, shape))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            color = if (fromUser) colors.inverseOnSurface else colors.onBackground,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        )
    }
}

@Composable
private fun ConversationDetailAvatar(
    conversation: Conversation,
    darkTheme: Boolean,
    avatarImage: ImageBitmap?,
) {
    val illustration = conversation.bookieIllustration()
    if (avatarImage == null && illustration != null) {
        BookieAvatar(illustration, null, Modifier.size(38.dp))
    } else {
        ConversationAvatar(
            character = conversation.character,
            size = 38.dp,
            name = conversation.name,
            avatarImage = avatarImage,
            darkTheme = darkTheme,
        )
    }
}

@Composable
private fun ConversationTypingIndicator(
    conversation: Conversation,
    darkTheme: Boolean,
    avatarImage: ImageBitmap?,
    label: String,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        ConversationDetailAvatar(conversation, darkTheme, avatarImage)
        Canvas(
            Modifier
                .size(62.dp, 40.dp)
                .background(colors.surface, shape)
                .border(1.dp, colors.outlineVariant, shape)
                .semantics { contentDescription = label },
        ) {
            repeat(3) { index ->
                drawCircle(
                    color = colors.outline,
                    radius = 2.5.dp.toPx(),
                    center = Offset(center.x + ((index - 1) * 12).dp.toPx(), center.y),
                )
            }
        }
    }
}

@Composable
private fun ConversationReplySuggestions(
    label: StringResource,
    suggestions: ImmutableList<String>,
    canSelect: (String) -> Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    indication: Indication? = LocalIndication.current,
) {
    val colors = MaterialTheme.colorScheme
    val background = if (isSystemInDarkTheme()) colors.background else colors.surface
    val shape = RoundedCornerShape(10.dp)
    val styles = bookieTextStyles()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(label),
            color = colors.onSurfaceVariant,
            style = styles.caption.copy(lineHeight = 14.sp),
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
                            .background(background)
                            .border(1.dp, colors.outlineVariant, shape)
                            .clickable(
                                interactionSource = null,
                                indication = indication,
                                enabled = canSelect(suggestion),
                                role = Role.Button,
                                onClick = { onSelect(suggestion) },
                            ).padding(horizontal = 14.dp, vertical = 8.dp),
                    color = colors.onSurfaceVariant,
                    style = styles.supportingText.copy(fontWeight = FontWeight.Medium, lineHeight = 18.sp),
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
    val shape = RoundedCornerShape(BookieRadius.Medium)
    val hint = stringResource(Res.string.conversation_message_hint, name)
    val sendLabel = stringResource(Res.string.conversation_send)
    val inputStyle =
        bookieTextStyles().bodyValue.copy(
            color = colors.onBackground,
            lineHeight = 16.sp,
        )
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = BookieSpacing.ButtonHeight)
                .background(colors.surface, shape)
                .border(1.dp, colors.outlineVariant, shape)
                .padding(start = 18.dp, top = 8.dp, end = 9.dp, bottom = 8.dp),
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
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(BookieAccentColors.Orange.copy(alpha = if (enabled) 1f else 0.4f))
                    .clickable(enabled = canSend, role = Role.Button, onClick = onSend)
                    .semantics { contentDescription = sendLabel },
            contentAlignment = Alignment.Center,
        ) {
            ConversationArtwork(Res.drawable.conversation_detail_send, Modifier.size(18.dp))
        }
    }
}

@Preview(name = "Light", widthDp = 430, heightDp = 932, uiMode = 16)
@Preview(name = "Dark", widthDp = 430, heightDp = 932, uiMode = 32)
@Composable
private fun ConversationDetailPreview() {
    ConversationDetailScreen(
        conversation = previewConversation().copy(originQuote = stringResource(Res.string.conversation_kromer_quote)),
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
                        ),
                    ),
                olderMessages = OlderMessagesUiState.EXHAUSTED,
            ),
        onIntent = {},
    )
}

@Preview(name = "First chat · Light", widthDp = 430, heightDp = 932, uiMode = 16)
@Preview(name = "First chat · Dark", widthDp = 430, heightDp = 932, uiMode = 32)
@Composable
private fun ConversationFirstChatPreview() {
    val greeting = ConversationMessage("greeting", stringResource(Res.string.conversation_kromer_first_message), fromUser = false)
    ConversationDetailScreen(
        conversation = previewConversation().copy(greetingId = greeting.id),
        uiState = ConversationDetailUiState.Success(persistentListOf(greeting), OlderMessagesUiState.EXHAUSTED),
        onBack = {},
        onIntent = {},
    )
}

private fun previewConversation(): Conversation =
    Conversation(
        id = "preview-kromer",
        character = ConversationCharacter.KROMER,
        name = "크로머",
        bookId = "demian",
        bookTitle = "데미안",
        lastMessage = null,
        updatedAt = Clock.System.now(),
        knowsUntil = ConversationChapter(1, "다리 밑"),
    )
