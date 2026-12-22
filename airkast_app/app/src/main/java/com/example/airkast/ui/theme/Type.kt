package com.example.airkast.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.airkast.R

/** 筐体・キーの刻印の書体(Kosugi)。 */
val EngravedFont = FontFamily(Font(R.font.kosugi_regular))

/** 表示窓の液晶の書体(DotGothic16)。収録外の文字は端末標準の書体で補われる。 */
val LcdFont = FontFamily(Font(R.font.dotgothic16_regular))

private fun engraved(size: TextUnit, line: TextUnit, lineBreak: LineBreak = LineBreak.Simple) = TextStyle(
    fontFamily = EngravedFont,
    fontWeight = FontWeight.Normal,
    // どちらの書体も 1 ウェイトだけ。太字の合成は字形がにじむので使わない
    fontSynthesis = FontSynthesis.None,
    fontSize = size,
    lineHeight = line,
    lineBreak = lineBreak,
)

private fun lcd(size: TextUnit, line: TextUnit, lineBreak: LineBreak = LineBreak.Simple) =
    engraved(size, line, lineBreak).copy(fontFamily = LcdFont)

/** 刻印の文字。Material の部品(メニュー・ダイアログ等)もこの書体で描く。強弱はサイズだけで付ける。 */
val AirkastTypography = Typography(
    displayLarge = engraved(40.sp, 52.sp),
    displayMedium = engraved(36.sp, 46.sp),
    displaySmall = engraved(32.sp, 42.sp),
    headlineLarge = engraved(30.sp, 40.sp, LineBreak.Heading),
    headlineMedium = engraved(26.sp, 36.sp, LineBreak.Heading),
    headlineSmall = engraved(22.sp, 32.sp, LineBreak.Heading),
    titleLarge = engraved(20.sp, 28.sp, LineBreak.Heading),
    titleMedium = engraved(17.sp, 24.sp, LineBreak.Heading),
    titleSmall = engraved(15.sp, 22.sp, LineBreak.Heading),
    bodyLarge = engraved(16.sp, 26.sp, LineBreak.Paragraph),
    bodyMedium = engraved(14.sp, 22.sp, LineBreak.Paragraph),
    bodySmall = engraved(13.sp, 20.sp, LineBreak.Paragraph),
    labelLarge = engraved(15.sp, 20.sp),
    labelMedium = engraved(13.sp, 18.sp),
    labelSmall = engraved(13.sp, 16.sp),
)

/** 番組名の改行。文節で折り返し、行頭に「ャ」「ー」などを置かない。 */
private val TitleBreak = LineBreak(
    strategy = LineBreak.Strategy.Balanced,
    strictness = LineBreak.Strictness.Strict,
    wordBreak = LineBreak.WordBreak.Phrase,
)

/** 液晶の文字。数字は等幅なので、時刻や進捗の桁がずれない。 */
object LcdType {
    val display = lcd(32.sp, 38.sp, TitleBreak)
    val time = lcd(20.sp, 24.sp)
    val title = lcd(18.sp, 24.sp, TitleBreak)
    val body = lcd(16.sp, 24.sp, LineBreak.Paragraph)
    val small = lcd(14.sp, 18.sp)
}
