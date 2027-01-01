package read.book.bookie.shared.presentation.reader.ui

import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.reader_characters_empty
import bookie.shared.generated.resources.reader_characters_failed
import bookie.shared.generated.resources.reader_characters_loading
import bookie.shared.generated.resources.reader_close
import bookie.shared.generated.resources.reader_like
import bookie.shared.generated.resources.reader_memo
import bookie.shared.generated.resources.reader_memo_edit
import bookie.shared.generated.resources.reader_share
import bookie.shared.generated.resources.reader_scene_characters
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import read.book.bookie.shared.presentation.reader.ReaderPalette
import read.book.bookie.shared.domain.book.BookCharacter
import read.book.bookie.shared.presentation.reader.PopupCharacters
import kotlin.math.roundToInt

// 문단을 눌렀을 때 뜨는 문장 팝업.

/** 문단 위(공간이 없으면 아래)에 팝업을 배치한다. 팝업 밖 터치는 아래 리더로 그대로 전달된다. */
@Composable
internal fun PopupLayer(
    anchorTop: Float,
    anchorBottom: Float,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val gap = 8.dp.roundToPx()
        var y = (anchorTop - placeable.height - gap).roundToInt()
        if (y < gap) {
            y = (anchorBottom + gap).roundToInt()
                .coerceAtMost(constraints.maxHeight - placeable.height - gap)
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place((constraints.maxWidth - placeable.width) / 2, y.coerceAtLeast(0))
        }
    }
}

@Composable
internal fun SentencePopup(
    palette: ReaderPalette,
    characters: PopupCharacters,
    liked: Boolean,
    memo: String?,
    onCharacter: (BookCharacter) -> Unit,
    onLike: () -> Unit,
    onMemo: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    val hasMemo = !memo.isNullOrBlank()
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .clip(shape)
            .background(palette.popupBackground)
            .border(1.dp, palette.popupBorder, shape)
            // 팝업 빈 영역 터치가 아래 리더로 새지 않도록
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ReaderIcons.ChatBubble, null, tint = palette.subText, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(Res.string.reader_scene_characters), color = palette.subText, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ReaderIcons.Close, stringResource(Res.string.reader_close), tint = palette.subText, modifier = Modifier.size(14.dp))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val list = (characters as? PopupCharacters.Loaded)?.list.orEmpty()
            list.take(2).forEach { character ->
                CharacterChip(character, palette, Modifier.weight(1f)) { onCharacter(character) }
            }
            if (list.isEmpty()) {
                Text(
                    when (characters) {
                        PopupCharacters.Loading -> stringResource(Res.string.reader_characters_loading)
                        PopupCharacters.Failed -> stringResource(Res.string.reader_characters_failed)
                        is PopupCharacters.Loaded -> stringResource(Res.string.reader_characters_empty)
                    },
                    color = palette.subText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 13.dp),
                )
            }
        }
        // 메모가 있으면 팝업 안에서 바로 보여준다
        if (hasMemo) {
            Box(Modifier.padding(top = 8.dp, end = 4.dp)) {
                MemoPreview(palette, memo.orEmpty(), onClick = onMemo)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            PopupAction(
                icon = if (liked) ReaderIcons.Favorite else ReaderIcons.FavoriteBorder,
                label = stringResource(Res.string.reader_like),
                tint = if (liked) palette.highlightTint else palette.text,
                textColor = palette.text,
                onClick = onLike,
            )
            Spacer(Modifier.width(20.dp))
            PopupAction(
                icon = ReaderIcons.Edit,
                label = stringResource(if (hasMemo) Res.string.reader_memo_edit else Res.string.reader_memo),
                tint = if (hasMemo) palette.highlightTint else palette.text,
                textColor = palette.text,
                onClick = onMemo,
            )
            Spacer(Modifier.width(20.dp))
            PopupAction(
                icon = ReaderIcons.Share,
                label = stringResource(Res.string.reader_share),
                tint = palette.text,
                textColor = palette.text,
                onClick = onShare,
            )
        }
    }
}

/** 서버가 주는 인물 그림을 붙이기 전까지 쓰는 바탕색 */
private val AVATAR_COLORS = listOf(0xFFCFDCCB, 0xFFDCCFC2, 0xFFC9D2E3, 0xFFF2D3C2, 0xFFCFC6E6)

@Composable
private fun CharacterChip(
    character: BookCharacter,
    palette: ReaderPalette,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.chipBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(AVATAR_COLORS[character.id.hashCode().mod(AVATAR_COLORS.size)])),
            contentAlignment = Alignment.Center,
        ) {
            Text(character.name.take(1), color = Color(0xFF2B2E33), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            character.name,
            color = palette.text,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(ReaderIcons.ArrowForward, null, tint = palette.subText, modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun PopupAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = textColor, fontSize = 11.sp)
    }
}
