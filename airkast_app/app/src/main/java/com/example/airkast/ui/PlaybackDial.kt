package com.example.airkast.ui

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor

/** ダイヤル 1 回転で動く再生位置。 */
const val DIAL_MS_PER_TURN = 60_000L

/** ローレット(縁の刻み)の数。 */
private const val DIAL_TEETH = 150

/** 刻み 1 つ分の回転を何コマの画像で描くか(`device_dial_0`〜)。 */
const val DIAL_FRAMES = 4

/** 再生位置に対応するダイヤルの向き(時計回り、0 以上 360 未満)。 */
fun dialDegrees(positionMs: Float): Float {
    val turn = positionMs / DIAL_MS_PER_TURN
    return (turn - floor(turn)) * 360f
}

/** ダイヤルの向きに合うローレットのコマ番号。 */
fun dialFrame(degrees: Float): Int {
    val pitch = 360f / DIAL_TEETH
    val phase = degrees / pitch
    return ((phase - floor(phase)) * DIAL_FRAMES).toInt().coerceIn(0, DIAL_FRAMES - 1)
}

/**
 * 指が中心のまわりを (x1, y1) から (x2, y2) へ動いたときの回転量(度、時計回りが正)。
 * 座標は中心からの距離で、y は下向き。±180 度をまたいでも短い側の回転として返す。
 */
fun rotationBetween(x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val delta = (atan2(y2, x2) - atan2(y1, x1)) * 180f / PI.toFloat()
    return when {
        delta > 180f -> delta - 360f
        delta < -180f -> delta + 360f
        else -> delta
    }
}

/** ダイヤルを [degrees] 回した後の再生位置。番組の範囲からは出ない。 */
fun jogPosition(fromMs: Float, degrees: Float, durationMs: Long): Float =
    (fromMs + degrees / 360f * DIAL_MS_PER_TURN).coerceIn(0f, durationMs.coerceAtLeast(0L).toFloat())

/** 目盛りの間隔(分)。[major] ごとに数字を付け、[minor] ごとに短い線を引く。 */
data class ScaleInterval(val major: Int, val minor: Int)

private val ScaleIntervals = listOf(
    ScaleInterval(1, 1),
    ScaleInterval(2, 1),
    ScaleInterval(5, 1),
    ScaleInterval(10, 1),
    ScaleInterval(15, 3),
    ScaleInterval(20, 2),
    ScaleInterval(30, 5),
    ScaleInterval(60, 10),
)

/** 数字が 7 個以内に収まる、いちばん細かい目盛り。 */
fun scaleIntervalFor(durationMs: Long): ScaleInterval {
    val minutes = durationMs / 60_000f
    return ScaleIntervals.firstOrNull { minutes / it.major <= 6f } ?: ScaleIntervals.last()
}
