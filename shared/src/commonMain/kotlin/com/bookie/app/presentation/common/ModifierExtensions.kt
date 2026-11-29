package com.bookie.app.presentation.common

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

internal fun Modifier.noRippleSelectable(
    selected: Boolean,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier =
    selectable(
        selected = selected,
        interactionSource = null,
        indication = null,
        role = role,
        onClick = onClick,
    )
