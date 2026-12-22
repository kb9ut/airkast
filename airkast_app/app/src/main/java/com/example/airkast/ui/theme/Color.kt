package com.example.airkast.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * 「実機」の色。1 台のラジオを写した見た目なので、OS のライト/ダークや壁紙の色には追従しない。
 *
 *  - 筐体: 黒い縮緬塗装。文字は白の刻印([Silk])
 *  - 表示窓: 緑がかったバックライトの液晶。文字は [LcdInk] / [LcdInkDim]
 *  - キー: 象牙色(選択中・主操作)と黒
 *  - 赤は指針と動作ランプだけに使う
 */
object DeviceColors {
    val Body = Color(0xFF17181A)

    val Silk = Color(0xFFD9DAD1)
    val SilkDim = Color(0xFFB4B6AD)

    val LcdGlow = Color(0xFFDDE4B8)
    val LcdEdge = Color(0xFFB2BD8C)
    val LcdInk = Color(0xFF141C0A)
    val LcdInkDim = Color(0xFF2F3B1A)
    val LcdLine = Color(0x73141C0A)
    val LcdFill = Color(0x33141C0A)

    val IvoryKeyInk = Color(0xFF1C1B16)
    val BlackKeyInk = Color(0xFFE4E5DC)

    val Needle = Color(0xFFC4200C)
    val NeedleShadow = Color(0x5928320A)
    val LampOn = Color(0xFFFF5530)
    val LampOff = Color(0xFF4A1A12)
}

/** ダイアログ・メニュー・スナックバーなど、Material の部品が使う配色(黒い樹脂パネル)。 */
internal val AirkastColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFDDE4B8),
    onPrimary = DeviceColors.LcdInk,
    primaryContainer = Color(0xFF3C4526),
    onPrimaryContainer = Color(0xFFDDE4B8),
    inversePrimary = Color(0xFF4F5B2C),
    secondary = Color(0xFFC9CABF),
    onSecondary = DeviceColors.IvoryKeyInk,
    secondaryContainer = Color(0xFF3A3B38),
    onSecondaryContainer = DeviceColors.Silk,
    tertiary = Color(0xFFFFB4A3),
    onTertiary = Color(0xFF5C1407),
    tertiaryContainer = Color(0xFF7A2415),
    onTertiaryContainer = Color(0xFFFFDAD2),
    error = Color(0xFFFFB4A3),
    onError = Color(0xFF5C1407),
    errorContainer = Color(0xFF7A2415),
    onErrorContainer = Color(0xFFFFDAD2),
    background = DeviceColors.Body,
    onBackground = DeviceColors.Silk,
    surface = DeviceColors.Body,
    onSurface = DeviceColors.Silk,
    surfaceVariant = Color(0xFF3A3B38),
    onSurfaceVariant = DeviceColors.SilkDim,
    surfaceTint = DeviceColors.Silk,
    inverseSurface = Color(0xFFD9DAD1),
    inverseOnSurface = DeviceColors.IvoryKeyInk,
    outline = Color(0xFF8C8D86),
    outlineVariant = Color(0xFF454641),
    scrim = Color.Black,
    surfaceBright = Color(0xFF3B3C3E),
    surfaceDim = Color(0xFF111213),
    surfaceContainerLowest = Color(0xFF0D0E0F),
    surfaceContainerLow = Color(0xFF1B1C1E),
    surfaceContainer = Color(0xFF212224),
    surfaceContainerHigh = Color(0xFF292A2C),
    surfaceContainerHighest = Color(0xFF333436),
)
