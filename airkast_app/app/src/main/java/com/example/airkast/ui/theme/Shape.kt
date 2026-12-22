package com.example.airkast.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material の部品(メニュー・ダイアログ等)の角丸。成型した樹脂パネルに合わせて小さめ。 */
val AirkastShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp),
)

/** 4dp グリッドのスペーシングトークン。 */
object Spacing {
    val xs: Dp = 4.dp
    val s: Dp = 8.dp
    val m: Dp = 12.dp
    val l: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

/** 筐体の左右の余白。 */
val BodyMargin: Dp = 18.dp

/** タッチターゲットの最小サイズ(アクセシビリティ)。 */
val MinTouchTarget: Dp = 48.dp
