package com.example.airkast.ui.components

import android.graphics.Matrix
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.airkast.R
import com.example.airkast.ui.theme.AirkastMotion
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.MinTouchTarget
import kotlin.math.max
import kotlin.math.roundToInt

/** 部品の画像(`drawable-nodpi/device_*`)は、すべて 1dp = 3px で描いてある。 */
private const val ART_PX_PER_DP = 3

@Composable
internal fun deviceArt(@DrawableRes id: Int): ImageBitmap = ImageBitmap.imageResource(id)

// ────────────────────────────────────────────────────────────
// 描画の補助
// ────────────────────────────────────────────────────────────

/**
 * 画像を 9 分割し、四隅の大きさを保ったまま引き伸ばして描く。
 *
 * @param corner 四隅として残す大きさ(画像の端から)
 * @param margin 画像の外周にある影のための余白。この分だけ描画領域の外にはみ出して描く
 */
internal fun DrawScope.drawNineSlice(image: ImageBitmap, corner: Dp, margin: Dp) {
    val srcCorner = (corner.value * ART_PX_PER_DP).roundToInt()
    val out = margin.toPx()
    val left = (-out).roundToInt()
    val top = (-out).roundToInt()
    val right = (size.width + out).roundToInt()
    val bottom = (size.height + out).roundToInt()
    val dstCorner = minOf(corner.toPx().roundToInt(), (right - left) / 2, (bottom - top) / 2)

    val srcX = intArrayOf(0, srcCorner, image.width - srcCorner, image.width)
    val srcY = intArrayOf(0, srcCorner, image.height - srcCorner, image.height)
    val dstX = intArrayOf(left, left + dstCorner, right - dstCorner, right)
    val dstY = intArrayOf(top, top + dstCorner, bottom - dstCorner, bottom)

    for (row in 0..2) for (col in 0..2) {
        val dstSize = IntSize(dstX[col + 1] - dstX[col], dstY[row + 1] - dstY[row])
        if (dstSize.width <= 0 || dstSize.height <= 0) continue
        drawImage(
            image = image,
            srcOffset = IntOffset(srcX[col], srcY[row]),
            srcSize = IntSize(srcX[col + 1] - srcX[col], srcY[row + 1] - srcY[row]),
            dstOffset = IntOffset(dstX[col], dstY[row]),
            dstSize = dstSize,
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** 筐体の縮緬塗装。継ぎ目のないタイルを敷き、左上から当たる光をむらとして重ねる。 */
@Composable
fun Modifier.devicePaint(): Modifier {
    val tile = deviceArt(R.drawable.device_paint)
    val density = LocalDensity.current.density
    val paint = remember(tile, density) {
        val shader = ImageShader(tile, TileMode.Repeated, TileMode.Repeated).apply {
            val scale = density / ART_PX_PER_DP
            setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        }
        ShaderBrush(shader)
    }
    return drawBehind {
        drawRect(paint)
        val reach = max(size.width, size.height)
        drawRect(
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.10f),
                0.45f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.42f),
                center = Offset(size.width * 0.15f, 0f),
                radius = reach * 1.05f,
            ),
        )
    }
}

// ────────────────────────────────────────────────────────────
// 表示窓
// ────────────────────────────────────────────────────────────

private val BezelWidth = 6.dp
private val WindowCorner = 8.dp

/** バックライトの付いた表示窓。中の文字色は [DeviceColors.LcdInk] になる。 */
@Composable
fun LcdWindow(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bezel = deviceArt(R.drawable.device_bezel)
    Box(
        modifier = modifier
            .drawBehind { drawNineSlice(bezel, corner = 28.dp, margin = 10.dp) }
            .padding(BezelWidth)
            .clip(RoundedCornerShape(WindowCorner))
            .drawWithContent {
                drawRect(
                    Brush.radialGradient(
                        0f to DeviceColors.LcdGlow,
                        1f to DeviceColors.LcdEdge,
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = max(size.width, size.height) * 0.72f,
                    ),
                )
                drawContent()
                drawRecess(depth = 14.dp.toPx())
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides DeviceColors.LcdInk, content = { content() })
    }
}

/** 窓の縁が内側に落とす影。光は左上から来るので、上と左を濃くする。 */
private fun DrawScope.drawRecess(depth: Float) {
    val dark = Color(0xFF1A2408)
    drawRect(Brush.verticalGradient(listOf(dark.copy(alpha = 0.42f), Color.Transparent), 0f, depth))
    drawRect(Brush.horizontalGradient(listOf(dark.copy(alpha = 0.32f), Color.Transparent), 0f, depth))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, dark.copy(alpha = 0.20f)), size.height - depth, size.height))
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, dark.copy(alpha = 0.20f)), size.width - depth, size.width))
}

// ────────────────────────────────────────────────────────────
// キー
// ────────────────────────────────────────────────────────────

/** キーの押され方。読み上げの役割と、押し込まれたままになるかどうかを決める。 */
sealed interface KeyAction {
    /** 押している間だけ沈む。 */
    data class Press(val onClick: () -> Unit) : KeyAction

    /** 並んだキーのうち 1 つが沈んだままになる(タブ・時間帯)。 */
    data class Select(val selected: Boolean, val role: Role, val onClick: () -> Unit) : KeyAction
}

/**
 * 筐体に埋まった押しボタン。押すと画像ごと沈むので、リップルは使わない。
 * [ivory] は象牙色のキー(選択中・主操作)、それ以外は黒いキー。
 */
@Composable
fun DeviceKey(
    action: KeyAction,
    modifier: Modifier = Modifier,
    ivory: Boolean = false,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val latched = action is KeyAction.Select && action.selected
    val down = pressed || latched

    val image = deviceArt(
        when {
            ivory && down -> R.drawable.device_key_ivory_down
            ivory -> R.drawable.device_key_ivory_up
            down -> R.drawable.device_key_black_down
            else -> R.drawable.device_key_black_up
        },
    )
    val gesture = when (action) {
        is KeyAction.Press -> Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = Role.Button,
            onClick = action.onClick,
        )
        is KeyAction.Select -> Modifier.selectable(
            selected = action.selected,
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = action.role,
            onClick = action.onClick,
        )
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget)
            .drawBehind { drawNineSlice(image, corner = 24.dp, margin = 8.dp) }
            .then(if (focused) Modifier.border(2.dp, DeviceColors.LcdGlow, RoundedCornerShape(8.dp)) else Modifier)
            .then(gesture),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (ivory) DeviceColors.IvoryKeyInk else DeviceColors.BlackKeyInk,
        ) {
            Box(
                modifier = Modifier.offset(y = if (down) 1.dp else 0.dp),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
    }
}

/** キーに刻んだ 1 行の文字。文字を拡大してキーに入り切らないときは、入る大きさまで縮める。 */
@Composable
fun KeyLabel(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.labelLarge) {
    val color = LocalContentColor.current
    // 下限は文字の拡大率に左右されない大きさにする(拡大しても必ず収まるように)
    val smallest = with(LocalDensity.current) { 10.dp.toSp() }
    BasicText(
        text = text,
        modifier = modifier.padding(horizontal = 4.dp),
        style = style.copy(textAlign = TextAlign.Center, lineHeight = TextUnit.Unspecified),
        color = { color },
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = smallest, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    )
}

// ────────────────────────────────────────────────────────────
// 切り替えスイッチ・ランプ・刻印
// ────────────────────────────────────────────────────────────

private val SwitchWidth = 132.dp
private val SwitchHeight = 52.dp
private val SwitchTravel = 40.dp

/** 左右に倒す金属のスイッチ。右が ON。読み上げの名前は呼び出し側で [modifier] に付ける。 */
@Composable
fun DeviceSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = deviceArt(R.drawable.device_switch_track)
    val knob = deviceArt(R.drawable.device_switch_knob)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shift by animateDpAsState(
        targetValue = if (checked) SwitchTravel else -SwitchTravel,
        animationSpec = AirkastMotion.spatial(),
        label = "switchKnob",
    )
    Canvas(
        modifier = modifier
            .size(SwitchWidth, SwitchHeight)
            .then(if (focused) Modifier.border(2.dp, DeviceColors.LcdGlow, RoundedCornerShape(26.dp)) else Modifier)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        drawArt(track, center)
        // ON 側の溝に見える色の印。色だけに頼らないよう、位置でも状態が分かる
        drawRoundRect(
            color = if (checked) DeviceColors.LampOn else DeviceColors.LampOff,
            topLeft = Offset(center.x - 34.dp.toPx(), center.y - 3.dp.toPx()),
            size = Size(16.dp.toPx(), 6.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx()),
            alpha = if (checked) 1f else 0f,
        )
        drawArt(knob, center + Offset(shift.toPx(), 0f))
    }
}

/** 部品の画像を、[at] を中心に実寸(1dp = 3px)で描く。 */
internal fun DrawScope.drawArt(image: ImageBitmap, at: Offset, scale: Float = 1f) {
    val width = image.width / ART_PX_PER_DP.toFloat() * density * scale
    val height = image.height / ART_PX_PER_DP.toFloat() * density * scale
    drawImage(
        image = image,
        dstOffset = IntOffset((at.x - width / 2).roundToInt(), (at.y - height / 2).roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
}

/** 動作ランプ。装飾なので読み上げない(状態は隣の文字が伝える)。 */
@Composable
fun Lamp(on: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val radius = 3.5.dp.toPx()
        if (on) {
            drawCircle(
                Brush.radialGradient(
                    listOf(DeviceColors.LampOn.copy(alpha = 0.55f), Color.Transparent),
                    center = center,
                    radius = size.minDimension / 2,
                ),
            )
        }
        drawCircle(Color.Black, radius + 1.dp.toPx())
        drawCircle(if (on) DeviceColors.LampOn else DeviceColors.LampOff, radius)
        drawCircle(Color.White.copy(alpha = if (on) 0.75f else 0.25f), radius * 0.3f, center - Offset(radius, radius) * 0.35f)
    }
}

/** 筐体に刷られた文字。 */
@Composable
fun SilkText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style.copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 2f)),
        color = DeviceColors.Silk,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
