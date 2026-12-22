package com.example.airkast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.airkast.AirkastProgram
import com.example.airkast.R
import com.example.airkast.favorites.FavoriteRow
import com.example.airkast.favorites.FavoriteRowStatus
import com.example.airkast.radikoTimestampFormat
import com.example.airkast.ui.ProgramDownloadState
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.MinTouchTarget
import com.example.airkast.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * お気に入りの 1 行。番組名・局名・最新回の日時、状態に応じた操作、自動DL のスイッチ、★(解除)。
 * 状態は [downloadState] と [autoRunning] だけから描画する。
 */
@Composable
fun FavoriteProgramRow(
    row: FavoriteRow,
    stationName: String,
    downloadState: ProgramDownloadState,
    autoRunning: Boolean,
    onDownloadClick: () -> Unit,
    onPlayClick: () -> Unit,
    onAutoDownloadChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val latest = row.latest
    // 自動取得が(別経路で)進行中で、進捗がまだ届いていない
    val waitingAuto = autoRunning && downloadState is ProgramDownloadState.Idle

    Column(
        modifier = modifier
            .fillMaxWidth()
            .lcdRow(downloadState.progressFraction)
            .padding(start = Spacing.m, end = 2.dp, top = Spacing.s, bottom = Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.favorite.title,
                    style = LcdType.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stationName,
                    style = LcdType.small,
                    color = DeviceColors.LcdInkDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LcdIconButton(
                icon = Icons.Filled.Star,
                contentDescription = stringResource(R.string.favorite_remove_for, row.favorite.title),
                onClick = onRemove,
            )
            if (latest != null) {
                when {
                    // DownloadButton の完了表示は押せない印なので、取得済みは別に再生ボタンを出す
                    downloadState is ProgramDownloadState.Completed -> LcdIconButton(
                        icon = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play, latest.title),
                        onClick = onPlayClick,
                    )
                    waitingAuto -> Spacer(Modifier.size(MinTouchTarget))
                    else -> DownloadButton(
                        state = downloadState,
                        programTitle = latest.title,
                        onClick = onDownloadClick,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 最新回の日時、または状態
            Text(
                text = when {
                    row.status == FavoriteRowStatus.LOADING -> stringResource(R.string.favorite_loading)
                    row.status == FavoriteRowStatus.ERROR -> stringResource(R.string.favorite_load_error)
                    latest == null -> stringResource(R.string.favorite_no_recent)
                    waitingAuto -> stringResource(R.string.favorite_auto_running)
                    else -> formatLatestHeadline(latest)
                },
                modifier = Modifier.weight(1f),
                style = LcdType.small,
                maxLines = 2,
            )
            Spacer(Modifier.width(Spacing.s))
            // ラベルとスイッチを 1 つの操作対象にまとめる(行全体が押せて、読み上げは番組名つきの 1 項目になる)
            val autoDownloadDescription = stringResource(R.string.favorite_auto_download_for, row.favorite.title)
            Row(
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .toggleable(
                        value = row.favorite.autoDownload,
                        role = Role.Switch,
                        onValueChange = onAutoDownloadChange,
                    )
                    .semantics { contentDescription = autoDownloadDescription }
                    .padding(horizontal = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.favorite_auto_download), style = LcdType.small)
                Spacer(Modifier.width(Spacing.s))
                LcdSwitch(checked = row.favorite.autoDownload)
            }
        }
    }
}

/** 液晶に描いたスイッチ。ON は塗りつぶしの枠の右、OFF は空の枠の左につまみが来る。 */
@Composable
private fun LcdSwitch(checked: Boolean) {
    Canvas(Modifier.size(38.dp, 20.dp)) {
        val line = 1.6.dp.toPx()
        val corner = CornerRadius(3.dp.toPx())
        val inset = Offset(line / 2, line / 2)
        val frame = Size(size.width - line, size.height - line)
        if (checked) drawRoundRect(DeviceColors.LcdInk, inset, frame, corner)
        drawRoundRect(DeviceColors.LcdInk, inset, frame, corner, style = Stroke(line))
        val pad = 4.dp.toPx()
        val knob = Size(12.dp.toPx(), size.height - pad * 2)
        drawRoundRect(
            color = if (checked) DeviceColors.LcdGlow else DeviceColors.LcdInk,
            topLeft = Offset(if (checked) size.width - pad - knob.width else pad, pad),
            size = knob,
            cornerRadius = CornerRadius(1.5.dp.toPx()),
        )
    }
}

/** 「1/24(土) 22:00 - 23:00」のような最新回の見出し。 */
private fun formatLatestHeadline(program: AirkastProgram): String {
    val date = runCatching {
        SimpleDateFormat("M/d(E)", Locale.JAPAN).format(radikoTimestampFormat().parse(program.startTime)!!)
    }.getOrDefault("")
    return "$date ${program.formattedDisplayTime}".trim()
}
