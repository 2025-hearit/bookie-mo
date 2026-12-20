package com.bookie.app.presentation.store

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.sheet_body
import bookie.shared.generated.resources.sheet_close
import bookie.shared.generated.resources.sheet_pending
import bookie.shared.generated.resources.sheet_title_format
import bookie.shared.generated.resources.store_back
import bookie.shared.generated.resources.store_buy_format
import bookie.shared.generated.resources.store_buy_no_price
import bookie.shared.generated.resources.store_empty
import bookie.shared.generated.resources.store_intro
import bookie.shared.generated.resources.store_loading
import bookie.shared.generated.resources.store_msg_invalid_response
import bookie.shared.generated.resources.store_msg_nothing_restored
import bookie.shared.generated.resources.store_msg_other_account
import bookie.shared.generated.resources.store_msg_pending
import bookie.shared.generated.resources.store_msg_product_unavailable
import bookie.shared.generated.resources.store_msg_purchased
import bookie.shared.generated.resources.store_msg_rejected
import bookie.shared.generated.resources.store_msg_restored
import bookie.shared.generated.resources.store_msg_revoked
import bookie.shared.generated.resources.store_msg_server_network
import bookie.shared.generated.resources.store_msg_server_unavailable
import bookie.shared.generated.resources.store_msg_signed_out
import bookie.shared.generated.resources.store_msg_store_misconfigured
import bookie.shared.generated.resources.store_msg_store_network
import bookie.shared.generated.resources.store_msg_store_unavailable
import bookie.shared.generated.resources.store_msg_store_unknown
import bookie.shared.generated.resources.store_owned
import bookie.shared.generated.resources.store_pending
import bookie.shared.generated.resources.store_purchasing
import bookie.shared.generated.resources.store_restore
import bookie.shared.generated.resources.store_restoring
import bookie.shared.generated.resources.store_retry
import bookie.shared.generated.resources.store_store_unavailable_hint
import bookie.shared.generated.resources.store_title
import com.bookie.app.domain.billing.BookOffer
import com.bookie.app.domain.billing.BookStoreState
import com.bookie.app.presentation.conversation.ConversationTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * 임시 상점 화면: 책 목록, 사기, 구매 복원. 홈(#13)·서재가 생기면 책 카드의 '사기'로 옮긴다.
 * 산 책은 다시 시작하지 않아도 바로 '가진 책'이 된다.
 */
@Composable
internal fun StoreScreen(
    viewModel: BookStoreViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }

    StoreScreenContent(
        state = state,
        message = message,
        onBack = {
            viewModel.consumeMessage()
            onBack()
        },
        onBuy = viewModel::buy,
        onRestore = viewModel::restore,
        onRetry = viewModel::refresh,
    )
}

@Composable
private fun StoreScreenContent(
    state: BookStoreState,
    message: StoreMessage?,
    onBack: () -> Unit,
    onBuy: (String) -> Unit,
    onRestore: () -> Unit,
    onRetry: () -> Unit,
) {
    ConversationTheme(isSystemInDarkTheme()) {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .safeDrawingPadding(),
        ) {
            TextButton(onClick = onBack, modifier = Modifier.padding(start = 12.dp).heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.store_back), color = colors.onSurfaceVariant, fontSize = 15.sp)
            }
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.store_title),
                    modifier = Modifier.semantics { heading() },
                    color = colors.onBackground,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 33.sp,
                )
                Text(stringResource(Res.string.store_intro), color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp)
                if (!state.storeAvailable && state.loaded) {
                    Text(
                        stringResource(Res.string.store_store_unavailable_hint),
                        color = colors.error,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
                message?.let { StoreMessageText(it) }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    state.offers.isEmpty() && state.loading -> {
                        item { Progress(Res.string.store_loading, Modifier.padding(24.dp)) }
                    }

                    state.offers.isEmpty() -> {
                        item {
                            Column(Modifier.padding(horizontal = 24.dp)) {
                                Text(stringResource(Res.string.store_empty), color = colors.onSurfaceVariant, fontSize = 15.sp)
                                TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(Res.string.store_retry), color = colors.onSurface)
                                }
                            }
                        }
                    }

                    else -> {
                        items(state.offers, key = { it.book }) { offer ->
                            OfferRow(
                                offer = offer,
                                buyEnabled = state.storeAvailable && state.purchasingBook == null,
                                purchasing = state.purchasingBook == offer.book,
                                onBuy = { onBuy(offer.book) },
                            )
                        }
                    }
                }
            }
            OutlineButton(
                enabled = !state.restoring,
                onClick = onRestore,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
            ) {
                if (state.restoring) {
                    Progress(Res.string.store_restoring)
                } else {
                    Text(stringResource(Res.string.store_restore), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OfferRow(
    offer: BookOffer,
    buyEnabled: Boolean,
    purchasing: Boolean,
    onBuy: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = offer.title,
            modifier = Modifier.weight(1f),
            color = colors.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(12.dp))
        when {
            offer.owned -> Text(stringResource(Res.string.store_owned), color = colors.onSurfaceVariant, fontSize = 14.sp)
            offer.pending -> Text(stringResource(Res.string.store_pending), color = colors.onSurfaceVariant, fontSize = 14.sp)
            purchasing -> Progress(Res.string.store_purchasing)
            else -> BuyButton(offer.price, enabled = buyEnabled, onClick = onBuy)
        }
    }
}

/**
 * 잠긴 장(`locked=true`)이나 챗 402 에서 띄우는 구매 시트. 산 뒤 [onUnlocked] 를 부르고 닫힌다.
 *
 * 리더는 [onUnlocked] 에서 책을 다시 열면(`openBook`) 잠겼던 장의 서명 URL 을 받는다. 앱을 다시 시작하지 않아도 된다.
 * [LocalBookStore] 가 없으면(결제를 붙이지 않은 플랫폼) 아무것도 보여 주지 않고 바로 닫는다.
 */
@Composable
internal fun LockedBookPurchase(
    book: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit,
) {
    val viewModel = LocalBookStore.current
    if (viewModel == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { if (!state.loaded) viewModel.refresh() }
    val offer = state.offer(book)
    val unsold = state.loaded && offer == null
    LaunchedEffect(offer?.owned, unsold) {
        when {
            offer?.owned == true -> onUnlocked()

            // 서버가 팔지 않는 책이면 시트를 띄울 수 없다.
            unsold -> onDismiss()
        }
    }
    if (offer == null || offer.owned) return
    BookPurchaseSheet(
        offer = offer,
        buyEnabled = state.storeAvailable && state.purchasingBook == null,
        purchasing = state.purchasingBook == book,
        message = message,
        onBuy = { viewModel.buy(book) },
        onDismiss = {
            viewModel.consumeMessage()
            onDismiss()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookPurchaseSheet(
    offer: BookOffer,
    buyEnabled: Boolean,
    purchasing: Boolean,
    message: StoreMessage?,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.sheet_title_format, offer.title),
                modifier = Modifier.semantics { heading() },
                color = colors.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(if (offer.pending) Res.string.sheet_pending else Res.string.sheet_body),
                color = colors.onSurfaceVariant,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            message?.takeIf { it != StoreMessage.Pending || !offer.pending }?.let { StoreMessageText(it) }
            when {
                offer.pending -> Unit
                purchasing -> Progress(Res.string.store_purchasing, Modifier.padding(vertical = 12.dp))
                else -> BuyButton(offer.price, enabled = buyEnabled, onClick = onBuy, modifier = Modifier.fillMaxWidth())
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.sheet_close), color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BuyButton(
    price: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled && price != null,
        shape = RoundedCornerShape(12.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface,
            ),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Text(
            text = if (price != null) stringResource(Res.string.store_buy_format, price) else stringResource(Res.string.store_buy_no_price),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun OutlineButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.surface,
                contentColor = colors.onSurface,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.onSurfaceVariant,
            ),
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).border(1.dp, colors.outlineVariant, shape),
    ) { content() }
}

@Composable
private fun Progress(
    label: StringResource,
    modifier: Modifier = Modifier,
) {
    val text = stringResource(label)
    CircularProgressIndicator(
        modifier = modifier.size(20.dp).semantics { contentDescription = text },
        color = MaterialTheme.colorScheme.inverseSurface,
        strokeWidth = 2.dp,
    )
}

@Composable
private fun StoreMessageText(message: StoreMessage) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = stringResource(message.text()),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (message.isSuccess || message == StoreMessage.Pending) colors.onSurface else colors.error,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
}

private fun StoreMessage.text(): StringResource =
    when (this) {
        StoreMessage.Purchased -> Res.string.store_msg_purchased
        StoreMessage.Pending -> Res.string.store_msg_pending
        StoreMessage.Restored -> Res.string.store_msg_restored
        StoreMessage.NothingRestored -> Res.string.store_msg_nothing_restored
        StoreMessage.StoreUnavailable -> Res.string.store_msg_store_unavailable
        StoreMessage.StoreNetwork -> Res.string.store_msg_store_network
        StoreMessage.ProductUnavailable -> Res.string.store_msg_product_unavailable
        StoreMessage.StoreMisconfigured -> Res.string.store_msg_store_misconfigured
        StoreMessage.StoreUnknown -> Res.string.store_msg_store_unknown
        StoreMessage.ServerNetwork -> Res.string.store_msg_server_network
        StoreMessage.Rejected -> Res.string.store_msg_rejected
        StoreMessage.OtherAccount -> Res.string.store_msg_other_account
        StoreMessage.ServerUnavailable -> Res.string.store_msg_server_unavailable
        StoreMessage.SignedOut -> Res.string.store_msg_signed_out
        StoreMessage.Revoked -> Res.string.store_msg_revoked
        StoreMessage.InvalidResponse -> Res.string.store_msg_invalid_response
    }

@Preview(name = "Light", widthDp = 430, heightDp = 872, uiMode = 16)
@Composable
private fun StoreScreenPreview() {
    StoreScreenContent(
        state =
            BookStoreState(
                offers =
                    listOf(
                        BookOffer("demian", "book_demian", "데미안", "₩5,900", owned = false, pending = false),
                        BookOffer("tale", "book_tale", "이야기", "₩4,900", owned = true, pending = false),
                    ),
                loaded = true,
            ),
        message = StoreMessage.Purchased,
        onBack = {},
        onBuy = {},
        onRestore = {},
        onRetry = {},
    )
}
