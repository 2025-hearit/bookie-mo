package read.book.bookie.shared.presentation.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.home_search
import bookie.shared.generated.resources.home_search_dark
import bookie.shared.generated.resources.home_search_light
import bookie.shared.generated.resources.pretendard_bold
import bookie.shared.generated.resources.pretendard_extra_bold
import bookie.shared.generated.resources.pretendard_medium
import bookie.shared.generated.resources.pretendard_regular
import bookie.shared.generated.resources.unbounded_bold
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BookieTypography(content: @Composable (brandFont: FontFamily) -> Unit) {
    val bodyFont =
        FontFamily(
            Font(Res.font.pretendard_regular, FontWeight.Normal),
            Font(Res.font.pretendard_medium, FontWeight.Medium),
            Font(Res.font.pretendard_bold, FontWeight.Bold),
            Font(Res.font.pretendard_extra_bold, FontWeight.ExtraBold),
        )
    val brandFont = FontFamily(Font(Res.font.unbounded_bold, FontWeight.Bold))

    ProvideTextStyle(TextStyle(fontFamily = bodyFont)) {
        content(brandFont)
    }
}

@Composable
internal fun BookieHeader(
    darkTheme: Boolean,
    brandFont: FontFamily,
    searchIcon: DrawableResource = if (darkTheme) Res.drawable.home_search_dark else Res.drawable.home_search_light,
    searchLabel: String = stringResource(Res.string.home_search),
    onSearch: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val searchAction =
        if (onSearch == null) {
            Modifier.semantics {
                role = Role.Button
                disabled()
            }
        } else {
            Modifier.clickable(role = Role.Button, onClick = onSearch)
        }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 18.dp).heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(28.dp).background(colors.primary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "B",
                    modifier = Modifier.clearAndSetSemantics {},
                    color = colors.onPrimary,
                    fontFamily = brandFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            Text(
                text = "Bookie",
                color = colors.onBackground,
                fontFamily = brandFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (-0.72).sp,
            )
        }
        Box(
            modifier =
                Modifier.size(48.dp).then(searchAction).semantics {
                    contentDescription = searchLabel
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(searchIcon),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}
