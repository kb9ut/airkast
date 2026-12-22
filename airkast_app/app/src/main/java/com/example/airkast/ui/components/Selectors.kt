package com.example.airkast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.airkast.AirkastStation
import com.example.airkast.R
import com.example.airkast.TimeFilter
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.Spacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

// ────────────────────────────────────────────────────────────
// 放送局(選局の目盛り)
// ────────────────────────────────────────────────────────────

/** 目盛り板の上で 1 局が占める幅。 */
private val StationPitch = 136.dp
private const val TICKS_PER_STATION = 10

/** 目盛りが止まってから選局するまでの待ち時間。 */
private const val SETTLE_MS = 120L

/**
 * 選局の目盛り。局名の並んだ板を左右に送り、中央の赤い指針に合わせると、その局が選ばれる。
 * 見えている局名をタップしても選べる。まだ選んでいないときは、指針を出さずに選択を促す。
 */
@Composable
fun StationScale(
    stations: List<AirkastStation>,
    selectedStationId: String?,
    onStationSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = stations.indexOfFirst { it.id == selectedStationId }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex.coerceAtLeast(0))
    val currentStations by rememberUpdatedState(stations)
    val currentSelected by rememberUpdatedState(selectedStationId)
    val currentOnSelected by rememberUpdatedState(onStationSelected)

    // 選択が変わったら(タップ・保存済みの選択の復元)、その局を指針の下まで送る
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex)
    }
    // 指で送って止まったら、指針の下の局を選ぶ。プログラムによるスクロールでは選ばない
    LaunchedEffect(listState) {
        var dragged = false
        coroutineScope {
            launch {
                listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) dragged = true }
            }
            snapshotFlow { listState.isScrollInProgress }
                .collectLatest { inProgress ->
                    if (inProgress || !dragged) return@collectLatest
                    // 指を離してから惰性で動き出すまでに一瞬止まるので、本当に止まったのを待って決める
                    delay(SETTLE_MS)
                    dragged = false
                    val info = listState.layoutInfo
                    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
                    val index = info.visibleItemsInfo
                        .minByOrNull { abs(it.offset + it.size / 2 - center) }?.index
                    val station = index?.let(currentStations::getOrNull)
                    if (station != null && station.id != currentSelected) currentOnSelected(station.id)
                }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val sidePadding = ((maxWidth - StationPitch) / 2).coerceAtLeast(0.dp)
        LazyRow(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Center),
            contentPadding = PaddingValues(horizontal = sidePadding),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .drawWithContent {
                    drawContent()
                    if (selectedIndex >= 0) drawNeedle(size.width / 2, size.height - 28.dp.toPx(), size.height)
                },
        ) {
            itemsIndexed(stations, key = { _, station -> station.id }) { _, station ->
                val selected = station.id == selectedStationId
                Box(
                    modifier = Modifier
                        .width(StationPitch)
                        .heightIn(min = 60.dp)
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onStationSelected(station.id) },
                        )
                        .drawBehind {
                            val step = size.width / TICKS_PER_STATION
                            for (i in 0 until TICKS_PER_STATION) {
                                val x = step * i
                                val tick = if (i == TICKS_PER_STATION / 2) 18.dp.toPx() else 9.dp.toPx()
                                drawLine(
                                    DeviceColors.LcdInk,
                                    Offset(x, size.height - 4.dp.toPx() - tick),
                                    Offset(x, size.height - 4.dp.toPx()),
                                    if (i == TICKS_PER_STATION / 2) 1.6.dp.toPx() else 1.dp.toPx(),
                                )
                            }
                        }
                        .padding(start = Spacing.xs, end = Spacing.xs, top = Spacing.s, bottom = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = station.name,
                        style = if (selected) LcdType.title else LcdType.small,
                        color = if (selected) DeviceColors.LcdInk else DeviceColors.LcdInkDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────
// 日付
// ────────────────────────────────────────────────────────────

/** 過去 7 日間の日付。選択中は液晶の反転表示にする。文字を拡大して入り切らないときは横に送れる。 */
@Composable
fun DateRow(
    dateList: List<Date>,
    selectedDate: Date,
    onDateSelected: (Date) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyFormat = remember { SimpleDateFormat("yyyyMMdd", Locale.JAPAN) }
    val dayFormat = remember { SimpleDateFormat("d", Locale.JAPAN) }
    val weekdayFormat = remember { SimpleDateFormat("E", Locale.JAPAN) }
    val selectedKey = keyFormat.format(selectedDate)
    val todayKey = keyFormat.format(Date())

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cell = maxWidth / dateList.size.coerceAtLeast(1)
        // 新しい日付が右端なので、入り切らないときは右端から見せる
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState(initial = Int.MAX_VALUE))
                .selectableGroup(),
        ) {
            dateList.forEach { date ->
                val key = keyFormat.format(date)
                val selected = key == selectedKey
                val ink = if (selected) DeviceColors.LcdGlow else DeviceColors.LcdInk
                Box(
                    modifier = Modifier
                        .widthIn(min = cell)
                        .heightIn(min = 52.dp)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onDateSelected(date) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .then(if (selected) Modifier.background(DeviceColors.LcdInk) else Modifier)
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (key == todayKey) stringResource(R.string.date_today) else weekdayFormat.format(date),
                            style = LcdType.small,
                            color = ink,
                            maxLines = 1,
                        )
                        Text(text = dayFormat.format(date), style = LcdType.body, color = ink, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────
// 時間帯
// ────────────────────────────────────────────────────────────

/** 時間帯のキー。選んだキーが象牙色になって沈んだままになる。 */
@Composable
fun TimeFilterKeys(
    selectedFilter: TimeFilter,
    onFilterSelected: (TimeFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        TimeFilter.entries.forEach { filter ->
            val selected = filter == selectedFilter
            // 「深夜 24-29」を名前と時刻の 2 行に分ける
            val label = stringResource(
                when (filter) {
                    TimeFilter.EARLY_MORNING -> R.string.filter_early_morning
                    TimeFilter.DAYTIME -> R.string.filter_daytime
                    TimeFilter.NIGHT -> R.string.filter_night
                    TimeFilter.MIDNIGHT -> R.string.filter_midnight
                },
            )
            DeviceKey(
                action = KeyAction.Select(selected, Role.RadioButton) { onFilterSelected(filter) },
                ivory = selected,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KeyLabel(label.substringBefore(' '))
                    KeyLabel(label.substringAfter(' '), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
