package com.example.airkast.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.airkast.R
import com.example.airkast.ui.dialDegrees
import com.example.airkast.ui.dialFrame
import com.example.airkast.ui.rotationBetween
import com.example.airkast.ui.theme.AirkastMotion
import com.example.airkast.ui.theme.DeviceColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** ダイヤルの画像 1 辺の大きさ。 */
private val DialArtSize = 300.dp

/** 指のくぼみの、中心からの距離。 */
private val DimpleOrbit = 82.dp

/** 中央の再生ボタンの直径。 */
private val CapDiameter = 84.dp

/** 指の振動を返す回転の間隔(5 秒分)。 */
private const val DETENT_DEGREES = 30f

/**
 * 秒送りのダイヤル。1 回転が 60 秒で、再生に合わせてゆっくり回る。中央は再生/一時停止ボタン。
 *
 * 光の当たり方は変えずに回して見せるため、画像は回転させず、縁の刻みのコマとくぼみの位置だけを動かす。
 * TalkBack では目盛りとスキップのキーで同じ操作ができるので、ダイヤル自体は読み上げない。
 *
 * @param positionMs 描画のたびに読む再生位置(アニメーション中の再コンポーズを避けるためラムダで受ける)
 */
@Composable
fun JogDial(
    positionMs: () -> Float,
    isPlaying: Boolean,
    enabled: Boolean,
    diameter: Dp,
    onJogStart: () -> Unit,
    onJog: (degrees: Float) -> Unit,
    onJogEnd: () -> Unit,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val frames = listOf(
        deviceArt(R.drawable.device_dial_0),
        deviceArt(R.drawable.device_dial_1),
        deviceArt(R.drawable.device_dial_2),
        deviceArt(R.drawable.device_dial_3),
    )
    val dimple = deviceArt(R.drawable.device_dial_dimple)
    val scale = diameter / DialArtSize
    val haptics = LocalHapticFeedback.current
    val currentStart by rememberUpdatedState(onJogStart)
    val currentJog by rememberUpdatedState(onJog)
    val currentEnd by rememberUpdatedState(onJogEnd)

    Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    var turned = 0f
                    detectDragGestures(
                        onDragStart = {
                            turned = 0f
                            currentStart()
                        },
                        onDragEnd = { currentEnd() },
                        onDragCancel = { currentEnd() },
                    ) { change, _ ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val from = change.previousPosition - center
                        val to = change.position - center
                        // 中心付近では少しの動きが大きな回転になるので無視する
                        if (to.getDistance() < size.width * 0.12f) return@detectDragGestures
                        val delta = rotationBetween(from.x, from.y, to.x, to.y)
                        if (floor(turned / DETENT_DEGREES) != floor((turned + delta) / DETENT_DEGREES)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        turned += delta
                        currentJog(delta)
                    }
                },
        ) {
            val degrees = dialDegrees(positionMs())
            drawArt(frames[dialFrame(degrees)], center, scale)
            val angle = (degrees - 90f) * PI.toFloat() / 180f
            val orbit = DimpleOrbit.toPx() * scale
            drawArt(dimple, center + Offset(cos(angle) * orbit, sin(angle) * orbit), scale)
        }
        PlayCap(isPlaying = isPlaying, onClick = onPlayPause, diameter = CapDiameter * scale)
    }
}

/** ダイヤル中央の再生/一時停止ボタン。見た目はダイヤルの画像に含まれ、ここでは印と押下の陰だけを描く。 */
@Composable
private fun PlayCap(isPlaying: Boolean, onClick: () -> Unit, diameter: Dp) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val description = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play)

    Box(
        modifier = Modifier
            .size(diameter)
            .clip(CircleShape)
            .then(if (focused) Modifier.border(2.dp, DeviceColors.LcdGlow, CircleShape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (pressed) Canvas(Modifier.fillMaxSize()) { drawCircle(Color.Black.copy(alpha = 0.38f)) }
        AnimatedContent(
            targetState = isPlaying,
            modifier = Modifier.offset(y = if (pressed) 1.dp else 0.dp),
            transitionSpec = { fadeIn(AirkastMotion.effects()) togetherWith fadeOut(AirkastMotion.effects()) },
            label = "playPauseIcon",
        ) { playing ->
            Icon(
                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(diameter * 0.52f),
                tint = DeviceColors.BlackKeyInk,
            )
        }
    }
}
