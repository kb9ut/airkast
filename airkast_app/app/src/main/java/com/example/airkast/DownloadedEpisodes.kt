package com.example.airkast

import com.example.airkast.service.HlsDownloadService
import java.io.File

/**
 * 連続再生で [current] の次に再生するダウンロード済みファイル。
 * ダウンロードした順 ([File.lastModified] の古い順。同じ時刻ならファイル名順) で
 * [current] の直後のものを返す。[current] が最も新しいか、すでに存在しなければ null。
 */
internal fun nextDownloadedFile(files: List<File>, current: File): File? {
    if (!current.exists()) return null
    val order = compareBy<File>({ it.lastModified() }, { it.name })
    return files
        .filter { it != current && order.compare(it, current) > 0 }
        .minWithOrNull(order)
}

/**
 * ダウンロード済みファイルの名前から再生用の [AirkastProgram] を組み立てる。
 * ファイル名に時刻が無い古い形式は、[programMap] (番組表) から番組IDで引く。
 */
internal fun programForDownloadedFile(
    file: File,
    programMap: Map<String, AirkastProgram> = emptyMap(),
): AirkastProgram {
    val fileName = file.name
    val parsed = HlsDownloadService.parseFileName(fileName)

    return if (parsed != null && parsed.startTime.isNotEmpty()) {
        val s = parsed.startTime
        val e = parsed.endTime
        val hour = if (s.length >= 10) s.substring(8, 10) else ""
        val minute = if (s.length >= 12) s.substring(10, 12) else ""
        val endHour = if (e.length >= 10) e.substring(8, 10) else ""
        val endMinute = if (e.length >= 12) e.substring(10, 12) else ""

        AirkastProgram(
            id = fileName,
            stationId = parsed.stationId,
            title = parsed.title,
            description = "",
            performer = "${parsed.stationId} | ${s.substring(4, 6)}/${s.substring(6, 8)} | $hour:$minute - $endHour:$endMinute",
            startTime = parsed.startTime,
            endTime = parsed.endTime,
            imageUrl = null,
        )
    } else {
        val programId = fileName.substringBefore("_")
        val titlePart = fileName.substringAfter("_").substringBeforeLast(".")
        programMap[programId] ?: AirkastProgram(
            id = programId,
            stationId = "",
            title = titlePart,
            description = "",
            performer = "",
            startTime = "",
            endTime = "",
            imageUrl = null,
        )
    }
}
