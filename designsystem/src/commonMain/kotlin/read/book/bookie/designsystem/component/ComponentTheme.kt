package read.book.bookie.designsystem.component

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import read.book.bookie.designsystem.foundation.BookieColors
import read.book.bookie.designsystem.foundation.LocalBookieColors

internal val componentColors: BookieColors
    @Composable get() =
        LocalBookieColors.current
            ?: if (isSystemInDarkTheme()) BookieColors.Dark else BookieColors.Light
