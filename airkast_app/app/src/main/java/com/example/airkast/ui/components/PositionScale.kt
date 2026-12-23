package com.example.airkast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.airkast.R
import com.example.airkast.ui.scaleIntervalFor
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.MinTouchTarget

private const val MINUTE_MS = 60_000f

/**
 * 再生位置の目盛り(分)と赤い指針。タップかドラッグで位置を選ぶ。
 * スライダーとして読み上げ、TalkBack の音量キー操作でも動かせる。
 */
@Composable
fun PositionScale(
    positionMs: () -> Float,
    durationMs: Long,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.player_seek)
    val shown = positionMs()
    val state = stringResource(
        R.string.player_position_description,
        formatTime(shown.toLong()),
        formatTime(durationMs),
    )
    val enabled = durationMs > 0
    val interval = scaleIntervalFor(durationMs)
    val measurer = rememberTextMeasurer()
    val numberStyle = LcdType.small.copy(color = DeviceColors.LcdInk)
    val numberHeight = with(LocalDensity.current) { numberStyle.lineHeight.toDp() }
    val currentStart by rememberUpdatedState(onScrubStart)
    val currentScrub by rememberUpdatedState(onScrub)
    val currentEnd by rememberUpdatedState(onScrubEnd)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(maxOf(MinTouchTarget, 34.dp + numberHeight))
            .semantics {
                contentDescription = label
                stateDescription = state
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..durationMs.coerceAtLeast(1L).toFloat())
                if (enabled) {
                    setProgress { target ->
                        currentStart()
                        currentScrub(target.coerceIn(0f, durationMs.toFloat()))
                        currentEnd()
                        true
                    }
                }
            }
            .focusable(enabled)
            .pointerInput(durationMs) {
                if (durationMs <= 0) return@pointerInput
                detectTapGestures { at ->
                    currentStart()
                    currentScrub(at.x.coerceIn(0f, size.width.toFloat()) / size.width * durationMs)
                    currentEnd()
                }
            }
            .pointerInput(durationMs) {
                if (durationMs <= 0) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { currentStart() },
                    onDragEnd = { currentEnd() },
                    onDragCancel = { currentEnd() },
                ) { change, _ ->
                    change.consume()
                    currentScrub(change.position.x.coerceIn(0f, size.width.toFloat()) / size.width * durationMs)
                }
            },
    ) {
        val baseline = 30.dp.toPx()
        drawLine(DeviceColors.LcdInk, Offset(0f, baseline), Offset(size.width, baseline), 1.dp.toPx())
        if (!enabled) return@Canvas

        var minute = 0
        var numberEnd = Float.NEGATIVE_INFINITY
        while (minute * MINUTE_MS <= durationMs) {
            val x = minute * MINUTE_MS / durationMs * size.width
            val major = minute % interval.major == 0
            val tick = if (major) 18.dp.toPx() else 9.dp.toPx()
            val stroke = if (major) 1.6.dp.toPx() else 1.dp.toPx()
            drawLine(DeviceColors.LcdInk, Offset(x, baseline - tick), Offset(x, baseline), stroke)
            if (major) {
                val number = measurer.measure(minute.toString(), numberStyle)
                val left = (x - number.size.width / 2f)
                    .coerceIn(0f, (size.width - number.size.width).coerceAtLeast(0f))
                // 文字を拡大したときに隣の数字と重なる分は省く
                if (left >= numberEnd) {
                    drawText(number, topLeft = Offset(left, baseline + 2.dp.toPx()))
                    numberEnd = left + number.size.width + 6.dp.toPx()
                }
            }
            minute += interval.minor
        }
        drawNeedle((positionMs() / durationMs).coerceIn(0f, 1f) * size.width, 0f, baseline + 4.dp.toPx())
    }
}

/** 赤い指針。目盛り板から少し浮いているので、右下に影を落とす。 */
internal fun DrawScope.drawNeedle(x: Float, top: Float, bottom: Float) {
    val shadow = Offset(3.dp.toPx(), 1.5.dp.toPx())
    val stroke = 2.6.dp.toPx()
    drawLine(DeviceColors.NeedleShadow, Offset(x, top) + shadow, Offset(x, bottom) + shadow, stroke)
    drawLine(DeviceColors.Needle, Offset(x, top), Offset(x, bottom), stroke)
}
