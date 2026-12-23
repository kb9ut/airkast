package com.example.airkast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.Spacing

/**
 * 空/エラー/未認証などの状態表示(表示窓の中)。記号 + 見出し + 説明 + 任意の操作。エラーは記号を反転表示にする。
 * 文字を拡大しても読み切れるように縦に送れる。リストの中に置くときは [scrollable] を false にする。
 */
@Composable
fun StateMessage(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isError: Boolean = false,
    scrollable: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isError) DeviceColors.LcdGlow else DeviceColors.LcdInk,
            modifier = Modifier
                .then(
                    if (isError) Modifier.background(DeviceColors.LcdInk, RoundedCornerShape(6.dp)) else Modifier,
                )
                .padding(Spacing.s)
                .size(36.dp),
        )
        Spacer(Modifier.height(Spacing.m))
        Text(text = title, style = LcdType.title, textAlign = TextAlign.Center)
        if (!body.isNullOrEmpty()) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = body,
                style = LcdType.body,
                color = DeviceColors.LcdInkDim,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            DeviceKey(action = KeyAction.Press(onAction)) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.m),
                )
            }
        }
    }
}

/** 読み込み中(表示窓の中)。 */
@Composable
fun LoadingMessage(
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = label, style = LcdType.body, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.m))
        LinearProgressIndicator(
            modifier = Modifier.size(width = 160.dp, height = 6.dp),
            color = DeviceColors.LcdInk,
            trackColor = DeviceColors.LcdFill,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
        )
    }
}
