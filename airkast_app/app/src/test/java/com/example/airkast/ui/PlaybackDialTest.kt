package com.example.airkast.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackDialTest {

    @Test
    fun `ダイヤルは60秒で1回転する`() {
        assertEquals(0f, dialDegrees(0f), 0.001f)
        assertEquals(90f, dialDegrees(15_000f), 0.001f)
        assertEquals(180f, dialDegrees(90_000f), 0.001f)
        assertEquals(0f, dialDegrees(120_000f), 0.001f)
    }

    @Test
    fun `刻み1つ分の回転で4コマが一巡する`() {
        assertEquals(listOf(0, 1, 2, 3, 0), listOf(0.1f, 0.7f, 1.3f, 1.9f, 2.5f).map(::dialFrame))
    }

    @Test
    fun `指の回転は時計回りが正で、左端をまたいでも短い側になる`() {
        assertEquals(90f, rotationBetween(1f, 0f, 0f, 1f), 0.01f)
        assertEquals(-90f, rotationBetween(1f, 0f, 0f, -1f), 0.01f)
        assertEquals(11.42f, rotationBetween(-1f, 0.1f, -1f, -0.1f), 0.01f)
    }

    @Test
    fun `ダイヤルで選ぶ位置は番組の範囲から出ない`() {
        assertEquals(70_000f, jogPosition(10_000f, 360f, 3_600_000L), 0.01f)
        assertEquals(0f, jogPosition(10_000f, -360f, 3_600_000L), 0.01f)
        assertEquals(3_600_000f, jogPosition(3_590_000f, 360f, 3_600_000L), 0.01f)
        assertEquals(0f, jogPosition(0f, 90f, 0L), 0.01f)
    }

    @Test
    fun `目盛りの数字は番組の長さによらず7個以内`() {
        assertEquals(ScaleInterval(1, 1), scaleIntervalFor(5 * 60_000L))
        assertEquals(ScaleInterval(10, 1), scaleIntervalFor(60 * 60_000L))
        assertEquals(ScaleInterval(20, 2), scaleIntervalFor(120 * 60_000L))
        for (minutes in 1L..360L) {
            val interval = scaleIntervalFor(minutes * 60_000L)
            assertTrue("$minutes 分", minutes / interval.major + 1 <= 7)
            assertEquals("$minutes 分", 0, interval.major % interval.minor)
        }
    }
}
