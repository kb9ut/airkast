package com.example.airkast.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.airkast.R
import com.example.airkast.ui.ProgramDownloadState
import com.example.airkast.ui.theme.AirkastMotion
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.MinTouchTarget

private enum class DownloadButtonKind { Idle, Queued, Active, Done, Failed }

private val ProgramDownloadState.kind: DownloadButtonKind
    get() = when (this) {
        ProgramDownloadState.Idle -> DownloadButtonKind.Idle
        ProgramDownloadState.Queued -> DownloadButtonKind.Queued
        is ProgramDownloadState.Downloading, is ProgramDownloadState.Converting -> DownloadButtonKind.Active
        ProgramDownloadState.Completed -> DownloadButtonKind.Done
        is ProgramDownloadState.Failed -> DownloadButtonKind.Failed
    }

/** 行の背景に進捗として塗る割合。進行中でなければ 0。 */
internal val ProgramDownloadState.progressFraction: Float
    get() = when (this) {
        is ProgramDownloadState.Downloading -> progress.coerceIn(0, 100) / 100f
        is ProgramDownloadState.Converting -> progress.coerceIn(0, 100) / 100f
        else -> 0f
    }

/**
 * 番組のダウンロードボタン(表示窓の中)。渡された [state] のみから描画する(副作用・参照なし)。
 *
 * 液晶は単色なので、状態は記号と文字だけで区別する。
 *  - Idle: 下向き矢印(押すと [onClick])
 *  - Queued: 「待機」
 *  - Downloading / Converting: 百分率(変換中は「変換」を添える)
 *  - Completed: チェック(押せない)
 *  - Failed: 反転表示の再試行(押すと [onClick])
 */
@Composable
fun DownloadButton(
    state: ProgramDownloadState,
    programTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = state.kind,
        modifier = modifier.defaultMinSize(MinTouchTarget, MinTouchTarget),
        contentAlignment = Alignment.Center,
        transitionSpec = { fadeIn(AirkastMotion.effects()) togetherWith fadeOut(AirkastMotion.effects()) },
        label = "downloadButton",
    ) { kind ->
        when (kind) {
            DownloadButtonKind.Idle -> IconButton(onClick = onClick, modifier = Modifier.size(MinTouchTarget)) {
                Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = stringResource(R.string.cd_download, programTitle),
                    tint = DeviceColors.LcdInk,
                )
            }

            DownloadButtonKind.Queued -> {
                val description = stringResource(R.string.cd_download_queued, programTitle)
                Box(
                    modifier = Modifier
                        .defaultMinSize(MinTouchTarget, MinTouchTarget)
                        .clearAndSetSemantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.state_pending_short), style = LcdType.body, maxLines = 1)
                }
            }

            DownloadButtonKind.Active -> ActiveProgress(state = state, programTitle = programTitle)

            DownloadButtonKind.Done -> Box(
                modifier = Modifier.size(MinTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.cd_downloaded, programTitle),
                    tint = DeviceColors.LcdInk,
                )
            }

            DownloadButtonKind.Failed -> IconButton(onClick = onClick, modifier = Modifier.size(MinTouchTarget)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.cd_download_failed, programTitle),
                    tint = DeviceColors.LcdGlow,
                    modifier = Modifier
                        .background(DeviceColors.LcdInk, RoundedCornerShape(3.dp))
                        .padding(4.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveProgress(state: ProgramDownloadState, programTitle: String) {
    val isConverting = state is ProgramDownloadState.Converting
    val percent = (state.progressFraction * 100).toInt()
    val description = stringResource(
        if (isConverting) R.string.state_muxing else R.string.state_downloading,
        percent,
    )
    Column(
        modifier = Modifier
            .defaultMinSize(MinTouchTarget, MinTouchTarget)
            .clearAndSetSemantics {
                contentDescription = programTitle
                stateDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(percent / 100f, 0f..1f)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (isConverting) Text(stringResource(R.string.state_muxing_short), style = LcdType.small, maxLines = 1)
        Text(stringResource(R.string.percent, percent), style = LcdType.body, maxLines = 1)
    }
}
