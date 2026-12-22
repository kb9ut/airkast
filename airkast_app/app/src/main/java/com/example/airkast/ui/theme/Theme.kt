package com.example.airkast.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** アプリのテーマ。筐体の見た目は 1 種類だけで、OS のライト/ダークや Dynamic Color には追従しない。 */
@Composable
fun AirkastTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AirkastColorScheme,
        typography = AirkastTypography,
        shapes = AirkastShapes,
        content = content,
    )
}
