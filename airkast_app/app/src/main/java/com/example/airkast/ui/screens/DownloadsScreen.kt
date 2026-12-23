package com.example.airkast.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.airkast.MainViewModel
import com.example.airkast.R
import com.example.airkast.UiState
import com.example.airkast.programForDownloadedFile
import com.example.airkast.service.HlsDownloadService
import com.example.airkast.ui.components.DownloadProgressRow
import com.example.airkast.ui.components.DownloadedFileRow
import com.example.airkast.ui.components.LcdIconButton
import com.example.airkast.ui.components.LcdWindow
import com.example.airkast.ui.components.StateMessage
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.MinTouchTarget
import com.example.airkast.ui.theme.Spacing

/** ダウンロード画面。1 枚の表示窓に、進行中と保存済みの番組を並べる。 */
@Composable
fun DownloadsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val downloadedFiles by viewModel.downloadedFiles.collectAsState()
    val ongoingDownloadStates by viewModel.ongoingDownloadStates.collectAsState()
    val programGuideState by viewModel.programGuideUiState.collectAsState()

    val ongoingTasks = remember(ongoingDownloadStates) {
        ongoingDownloadStates.filterValues {
            it is HlsDownloadService.DownloadStatus.InProgress ||
                it is HlsDownloadService.DownloadStatus.Pending ||
                it is HlsDownloadService.DownloadStatus.Muxing
        }.toList()
    }

    val programMap = remember(programGuideState) {
        val state = programGuideState
        if (state is UiState.Success) state.data.associateBy { it.id } else emptyMap()
    }

    LcdWindow(modifier = modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            // ── ダウンロード中 ──
            if (ongoingTasks.isNotEmpty()) {
                item { SectionHeader(title = stringResource(R.string.section_ongoing)) }
                items(ongoingTasks) { (programId, status) ->
                    DownloadProgressRow(status = status, onCancel = { viewModel.cancelDownload(programId) })
                }
            }

            // ── ダウンロード済み ──
            item {
                SectionHeader(
                    title = stringResource(R.string.section_downloaded),
                    trailing = {
                        LcdIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.refresh),
                            onClick = { viewModel.onScanForDownloads() },
                        )
                    },
                )
            }

            if (downloadedFiles.isEmpty()) {
                item {
                    StateMessage(
                        icon = Icons.Outlined.LibraryMusic,
                        title = stringResource(R.string.empty_downloads_title),
                        body = stringResource(R.string.empty_downloads_body),
                        modifier = Modifier.padding(vertical = Spacing.xxl),
                        scrollable = false,
                    )
                }
            } else {
                items(downloadedFiles) { file ->
                    val parsed = HlsDownloadService.parseFileName(file.name)
                    DownloadedFileRow(
                        title = parsed?.title ?: file.name.substringBeforeLast("."),
                        subInfo = downloadedFileSubInfo(parsed),
                        onPlayClick = { viewModel.onPlayFile(file, programForDownloadedFile(file, programMap)) },
                        onDeleteClick = { viewModel.onDeleteFile(file) },
                    )
                }
            }
        }
    }
}

/** 区切りの見出し。液晶の反転表示で、番組の行と見分ける。 */
@Composable
private fun SectionHeader(
    title: String,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .padding(start = Spacing.m, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = LcdType.small,
            color = DeviceColors.LcdGlow,
            modifier = Modifier
                .semantics { heading() }
                .background(DeviceColors.LcdInk, RoundedCornerShape(3.dp))
                .padding(horizontal = Spacing.s, vertical = 3.dp),
        )
        trailing()
    }
}

private fun downloadedFileSubInfo(parsed: HlsDownloadService.Companion.ParsedFileName?): String {
    if (parsed == null || parsed.startTime.isEmpty()) return ""
    val s = parsed.startTime
    val dateStr = "${s.substring(4, 6)}/${s.substring(6, 8)} ${s.substring(8, 10)}:${s.substring(10, 12)}"
    return if (parsed.stationId.isNotEmpty()) "${parsed.stationId} $dateStr" else dateStr
}
