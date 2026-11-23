package com.example.airkast

import androidx.media3.common.C
import com.example.airkast.service.PlayerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class PlayerServiceLogicTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    // --- toUserMessage ---

    @Test
    fun toUserMessage_mapsHttpStatusInCauseMessage() {
        assertEquals(
            "エリア外エラー: この番組はお住まいの地域では再生できません",
            PlayerService.toUserMessage("src error", RuntimeException("Response code: 403")),
        )
        assertEquals(
            "番組が見つかりません",
            PlayerService.toUserMessage("src error", RuntimeException("Response code: 404")),
        )
        assertEquals(
            "認証エラー: アプリを再起動してください",
            PlayerService.toUserMessage("src error", RuntimeException("Response code: 401")),
        )
    }

    @Test
    fun toUserMessage_mapsNetworkExceptions() {
        assertEquals(
            "ネットワークエラー: インターネット接続を確認してください",
            PlayerService.toUserMessage("src error", UnknownHostException("host")),
        )
        assertEquals(
            "タイムアウト: 通信に時間がかかっています",
            PlayerService.toUserMessage("src error", SocketTimeoutException("timeout")),
        )
    }

    @Test
    fun toUserMessage_fallsBackToGenericMessage() {
        assertEquals("再生エラー: decoder failed", PlayerService.toUserMessage("decoder failed", null))
        assertEquals("再生エラー: 不明なエラー", PlayerService.toUserMessage(null, null))
    }

    @Test
    fun toUserMessage_httpStatusTakesPriorityOverExceptionType() {
        // 403 を含むメッセージは、例外型より先に判定される
        assertEquals(
            "エリア外エラー: この番組はお住まいの地域では再生できません",
            PlayerService.toUserMessage("x", UnknownHostException("403")),
        )
    }

    // --- duration ---

    @Test
    fun knownDurationMs_prefersProgramDuration() {
        assertEquals(3_600_000L, PlayerService.knownDurationMs(3_600_000L, 1_000L))
    }

    @Test
    fun knownDurationMs_usesExoDurationWhenProgramDurationMissing() {
        assertEquals(1_000L, PlayerService.knownDurationMs(0L, 1_000L))
    }

    @Test
    fun knownDurationMs_returnsNullWhenNeitherIsUsable() {
        assertNull(PlayerService.knownDurationMs(0L, C.TIME_UNSET))
        assertNull(PlayerService.knownDurationMs(0L, 0L))
    }

    // --- 位置保存 ---

    @Test
    fun shouldSavePosition_requiresPositivePositionAndDuration() {
        assertTrue(PlayerService.shouldSavePosition(1L, 1L))
        assertFalse(PlayerService.shouldSavePosition(0L, 1_000L))
        assertFalse(PlayerService.shouldSavePosition(1_000L, 0L))
        assertFalse(PlayerService.shouldSavePosition(1_000L, C.TIME_UNSET))
    }

    // --- nextFileToPlay ---

    private fun downloaded(name: String, lastModified: Long): File =
        tempFolder.newFile(name).apply { setLastModified(lastModified) }

    @Test
    fun nextFileToPlay_returnsNextWhenContinuousIsOn() {
        val a = downloaded("a.m4a", 1_000_000)
        val b = downloaded("b.m4a", 2_000_000)

        assertEquals(b, PlayerService.nextFileToPlay(true, true, a.path, listOf(a, b)))
    }

    @Test
    fun nextFileToPlay_returnsNullWhenContinuousIsOff() {
        val a = downloaded("a.m4a", 1_000_000)
        val b = downloaded("b.m4a", 2_000_000)

        assertNull(PlayerService.nextFileToPlay(false, true, a.path, listOf(a, b)))
    }

    @Test
    fun nextFileToPlay_returnsNullForStreaming() {
        val a = downloaded("a.m4a", 1_000_000)
        val b = downloaded("b.m4a", 2_000_000)

        assertNull(PlayerService.nextFileToPlay(true, true, null, listOf(a, b)))
    }

    @Test
    fun nextFileToPlay_returnsNullWhenEndedWhilePaused() {
        // 一時停止中に末尾までシークして終わった場合は、次の回を勝手に鳴らさない
        val a = downloaded("a.m4a", 1_000_000)
        val b = downloaded("b.m4a", 2_000_000)

        assertNull(PlayerService.nextFileToPlay(true, false, a.path, listOf(a, b)))
    }

    // --- positionKey ---

    @Test
    fun positionKey_isTheFileNameWhicheverTabStartedPlayback() {
        // お気に入りタブ(番組ID)とダウンロード画面・連続再生(ファイル名)で同じ位置を使う
        assertEquals(
            "TBS_アフター6_20260124220000_20260124230000.m4a",
            PlayerService.positionKey("/data/downloads/TBS_アフター6_20260124220000_20260124230000.m4a"),
        )
    }
}
