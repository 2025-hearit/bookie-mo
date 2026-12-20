package com.bookie.app.presentation.login

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bookie.shared.generated.resources.Res
import bookie.shared.generated.resources.login_apple
import org.jetbrains.compose.resources.stringResource

/**
 * Android 는 Apple 로그인을 붙이지 않아(`AppAuth.appleSignInProvider` = null) 화면에 나오지 않는다.
 * 붙이게 되면(웹 흐름 + 서비스 id) Apple 로고 자산을 받아 HIG 에 맞게 바꾼다.
 */
@Composable
internal actual fun AppleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            ),
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        Text(text = stringResource(Res.string.login_apple), fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
