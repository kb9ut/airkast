package com.example.airkast.favorites

import com.example.airkast.AirkastProgram
import com.example.airkast.isProgramDownloaded
import java.io.File

/** お気に入りと番組表から、自動ダウンロードすべき「新しい回」を判定する純粋関数。 */
object FavoriteMatcher {
    /** タイムフリーに反映されるまでの余裕 */
    const val END_MARGIN_MS = 5 * 60 * 1000L

    /** タイムフリーで聴ける期間 */
    const val WINDOW_MS = 7 * 24 * 60 * 60 * 1000L

    /** 1 つの回に対する自動ダウンロードの試行上限 */
    const val MAX_ATTEMPTS = 3

    /**
     * 次をすべて満たす番組を放送開始の古い順に返す。
     * 1. 自動DL ON のお気に入りと、局ID・正規化した番組名が一致する
     * 2. 放送終了が (現在 − [END_MARGIN_MS]) 以前
     * 3. 放送開始が (現在 − [WINDOW_MS]) 以降
     * 4. 自動DL を有効にした時刻より後に放送を終える([Favorite.autoDownloadSince])
     * 5. 取得済みでない(ファイルが無い、かつ過去に取得済みとして記録されていない)
     * 6. 失敗回数が [MAX_ATTEMPTS] 未満
     *
     * [handled] は過去に自動DL した(またはすでに保存されていた)回のキー。
     * ユーザーがファイルを削除しても、その回を再ダウンロードしないために使う。
     */
    fun findNewEpisodes(
        favorites: List<Favorite>,
        programs: List<AirkastProgram>,
        nowMs: Long,
        downloadedFiles: List<File>,
        failures: Map<String, Int>,
        handled: Set<String> = emptySet(),
    ): List<AirkastProgram> {
        val targets = favorites.filter { it.autoDownload }.associate { (it.stationId to it.key) to it.autoDownloadSince }
        if (targets.isEmpty()) return emptyList()

        return programs
            .distinctBy { Triple(it.stationId, it.startTime, it.endTime) }
            .filter { (it.stationId to normalizeProgramTitle(it.title)) in targets }
            .filter { program ->
                val (start, end) = program.timeRangeMs() ?: return@filter false
                val since = targets.getValue(program.stationId to normalizeProgramTitle(program.title))
                program.hasEndedForDownload(nowMs) && start >= nowMs - WINDOW_MS && end > since
            }
            .filterNot { it.episodeKey in handled }
            .filterNot { isProgramDownloaded(downloadedFiles, it) }
            .filter { (failures[it.episodeKey] ?: 0) < MAX_ATTEMPTS }
            .sortedBy { it.startTime }
    }
}
