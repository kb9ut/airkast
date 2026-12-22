package com.example.airkast.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.airkast.AirkastProgram
import com.example.airkast.R
import com.example.airkast.service.HlsDownloadService
import com.example.airkast.ui.ProgramDownloadState
import com.example.airkast.ui.theme.AirkastMotion
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.MinTouchTarget
import com.example.airkast.ui.theme.Spacing

// ────────────────────────────────────────────────────────────
// 表示窓の中の行に共通の部品
// ────────────────────────────────────────────────────────────

/** 行の下の区切り線と、左から伸びる進捗の塗り([progress] が 0 なら塗らない)。 */
@Composable
internal fun Modifier.lcdRow(progress: Float = 0f): Modifier {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = AirkastMotion.effects(),
        label = "rowProgress",
    )
    return drawBehind {
        if (animated > 0f) drawRect(DeviceColors.LcdFill, size = Size(size.width * animated, size.height))
        val line = 1.dp.toPx()
        drawRect(DeviceColors.LcdLine, Offset(0f, size.height - line), Size(size.width, line))
    }
}

/** 表示窓の中の記号ボタン(48dp)。 */
@Composable
internal fun LcdIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(MinTouchTarget)) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = DeviceColors.LcdInk)
    }
}

/** タイトル(2 行まで)と補足(1 行)。 */
@Composable
private fun RowScope.TitleAndDetail(title: String, detail: String) {
    Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = LcdType.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (detail.isNotEmpty()) {
            Text(
                text = detail,
                style = LcdType.small,
                color = DeviceColors.LcdInkDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ────────────────────────────────────────────────────────────
// 番組行(番組を探す)
// ────────────────────────────────────────────────────────────

/**
 * 番組表の 1 行。左に時刻、中央にタイトルと出演者、右に★とダウンロードボタン。
 * [downloadState] だけから描画するので、状態判定は呼び出し側([resolveProgramDownloadState])に集約される。
 */
@Composable
fun ProgramRow(
    program: AirkastProgram,
    downloadState: ProgramDownloadState,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val times = program.formattedDisplayTime.split(" - ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .lcdRow(downloadState.progressFraction)
            .heightIn(min = 76.dp)
            .padding(start = Spacing.m, end = 2.dp, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.widthIn(min = 54.dp)) {
            Text(text = times.first(), style = LcdType.time, maxLines = 1)
            if (times.size == 2) {
                Text(text = times[1], style = LcdType.small, color = DeviceColors.LcdInkDim, maxLines = 1)
            }
        }
        Spacer(Modifier.width(Spacing.m))
        TitleAndDetail(title = program.title, detail = program.performer)

        if (onToggleFavorite != null) {
            LcdIconButton(
                icon = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                onClick = onToggleFavorite,
            )
        }
        if (program.isDownloadable) {
            DownloadButton(state = downloadState, programTitle = program.title, onClick = onDownloadClick)
        } else {
            val description = stringResource(R.string.program_not_downloadable)
            Box(
                modifier = Modifier
                    .size(MinTouchTarget)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = DeviceColors.LcdInkDim)
            }
        }
    }
}

// ────────────────────────────────────────────────────────────
// 進行中のダウンロード(ダウンロード画面)
// ────────────────────────────────────────────────────────────

@Composable
fun DownloadProgressRow(
    status: HlsDownloadService.DownloadStatus,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val percent = when (status) {
        is HlsDownloadService.DownloadStatus.InProgress -> status.progress
        is HlsDownloadService.DownloadStatus.Muxing -> status.progress
        else -> 0
    }.coerceIn(0, 100)
    val statusText = when (status) {
        is HlsDownloadService.DownloadStatus.Pending -> stringResource(R.string.state_pending)
        is HlsDownloadService.DownloadStatus.InProgress -> stringResource(R.string.state_downloading, percent)
        is HlsDownloadService.DownloadStatus.Muxing -> stringResource(R.string.state_muxing, percent)
        else -> ""
    }
    val program = status.program

    Row(
        modifier = modifier
            .fillMaxWidth()
            .lcdRow(percent / 100f)
            .heightIn(min = 76.dp)
            .padding(start = Spacing.m, end = 2.dp, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = program.title, style = LcdType.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${program.formattedDisplayDate} ${program.formattedDisplayTime}",
                style = LcdType.small,
                color = DeviceColors.LcdInkDim,
                maxLines = 1,
            )
            Text(text = statusText, style = LcdType.body, maxLines = 1)
        }
        LcdIconButton(
            icon = Icons.Default.Close,
            contentDescription = stringResource(R.string.cd_cancel_download, program.title),
            onClick = onCancel,
        )
    }
}

// ────────────────────────────────────────────────────────────
// ダウンロード済みファイル行
// ────────────────────────────────────────────────────────────

@Composable
fun DownloadedFileRow(
    title: String,
    subInfo: String,
    onPlayClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .lcdRow()
            .clickable(onClickLabel = stringResource(R.string.cd_play, title), onClick = onPlayClick)
            .heightIn(min = 76.dp)
            .padding(start = Spacing.m, end = 2.dp, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
        TitleAndDetail(title = title, detail = subInfo)
        LcdIconButton(
            icon = Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.cd_delete, title),
            onClick = onDeleteClick,
        )
    }
}
