package com.example.airkast.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaMetadata
import com.example.airkast.AirkastProgram
import com.example.airkast.MainViewModel
import com.example.airkast.R
import com.example.airkast.UiState
import com.example.airkast.getParcelableCompat
import com.example.airkast.radikoTimestampFormat
import com.example.airkast.service.PlayerCommands
import com.example.airkast.ui.jogPosition
import com.example.airkast.ui.theme.BodyMargin
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.LcdType
import com.example.airkast.ui.theme.MinTouchTarget
import com.example.airkast.ui.theme.Spacing
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

private val PlaybackSpeeds = listOf(0.5f, 0.8f, 1.0f, 1.25f, 1.5f, 1.8f, 2.0f)

/** シーク後、プレーヤーから新しい位置が届くまで選んだ位置を表示しておく時間。 */
private const val SEEK_SETTLE_MS = 1_200L

// ────────────────────────────────────────────────────────────
// 表示する再生位置
// ────────────────────────────────────────────────────────────

/**
 * ダイヤル・目盛り・スキップで選んだ位置。
 *
 * 一時停止中はプレーヤーから位置が届かないため、選んだ位置([target])をここで覚えて表示する。
 * 指を離したときに 1 回だけシークする。
 */
@Stable
class PlayerPositionState internal constructor(private val seekTo: (Long) -> Unit) {
    var target by mutableStateOf<Float?>(null)
        private set
    var holding by mutableStateOf(false)
        private set

    fun start(fromMs: Float) {
        target = fromMs
        holding = true
    }

    fun moveTo(positionMs: Float) {
        target = positionMs
    }

    /** 指を離した。選んだ位置へシークする。 */
    fun commit() {
        holding = false
        target?.let { seekTo(it.toLong()) }
    }

    /** スキップのように、シークはすでに済んでいて表示だけを合わせる。 */
    fun show(positionMs: Float) {
        target = positionMs
    }

    fun clear() {
        target = null
        holding = false
    }
}

@Composable
fun rememberPlayerPositionState(viewModel: MainViewModel): PlayerPositionState {
    val state = remember(viewModel) { PlayerPositionState(viewModel::seekTo) }
    val isPlaying by viewModel.isPlaying.collectAsState()
    val metadata by viewModel.mediaMetadata.collectAsState()
    // 別の番組に変わったら、前の番組で選んだ位置を捨てる
    LaunchedEffect(metadata?.title) { state.clear() }
    // 再生中は実際の位置が届くので、少し待って元に戻す
    LaunchedEffect(state.target, state.holding, isPlaying) {
        if (state.target != null && !state.holding && isPlaying) {
            delay(SEEK_SETTLE_MS)
            state.clear()
        }
    }
    return state
}

/** 番組を読み込んでいて、プレーヤーを表示するべきか。 */
@Composable
fun isPlayerVisible(viewModel: MainViewModel): Boolean {
    val metadata by viewModel.mediaMetadata.collectAsState()
    val duration by viewModel.playbackDuration.collectAsState()
    return metadata != null || duration != 0L
}

// ────────────────────────────────────────────────────────────
// ミニプレーヤー(タブの上の細い表示窓 + 再生キー)
// ────────────────────────────────────────────────────────────

@Composable
fun MiniPlayer(
    viewModel: MainViewModel,
    positionState: PlayerPositionState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metadata by viewModel.mediaMetadata.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val position by viewModel.playbackPosition.collectAsState()
    val duration by viewModel.playbackDuration.collectAsState()
    val shown = positionState.target ?: position.toFloat()
    val expandLabel = stringResource(R.string.player_expand)
    val playLabel = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LcdWindow(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget)
                    .clickable(onClickLabel = expandLabel, onClick = onExpand)
                    .drawBehind {
                        if (duration <= 0) return@drawBehind
                        val height = 3.dp.toPx()
                        val fraction = (shown / duration).coerceIn(0f, 1f)
                        drawRect(DeviceColors.LcdFill, Offset(0f, size.height - height), Size(size.width, height))
                        drawRect(DeviceColors.LcdInk, Offset(0f, size.height - height), Size(size.width * fraction, height))
                    }
                    .padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EqualizerBars(playing = isPlaying, color = DeviceColors.LcdInk)
                Spacer(Modifier.width(Spacing.m))
                Text(
                    text = metadata?.title?.toString() ?: stringResource(R.string.player_loading_title),
                    modifier = Modifier.weight(1f),
                    style = LcdType.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(Spacing.s))
                Text(text = formatTime(shown.toLong()), style = LcdType.small, maxLines = 1)
            }
        }
        DeviceKey(
            action = KeyAction.Press { viewModel.playPause() },
            ivory = true,
            modifier = Modifier
                .width(60.dp)
                .fillMaxHeight()
                .semantics { contentDescription = playLabel },
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

// ────────────────────────────────────────────────────────────
// 全画面のプレーヤー
// ────────────────────────────────────────────────────────────

@Composable
fun FullPlayer(
    viewModel: MainViewModel,
    positionState: PlayerPositionState,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCollapse)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .devicePaint()
            // 背面の一覧にタップが抜けないようにする
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding()
            .padding(horizontal = BodyMargin),
    ) {
        val wide = maxWidth > maxHeight
        val height = maxHeight
        val width = maxWidth
        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = Spacing.m),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    PlayerHeader(viewModel, onCollapse)
                    ProgramWindow(viewModel, positionState)
                    SkipKeys(viewModel, positionState)
                    SpeedAndContinuous(viewModel)
                }
                PlayerDial(viewModel, positionState, diameter = minOf(height * 0.9f, width * 0.42f, 320.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = height)
                    .padding(bottom = Spacing.l),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PlayerHeader(viewModel, onCollapse)
                ProgramWindow(viewModel, positionState)
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SilkText(stringResource(R.string.player_dial_back), Modifier.align(Alignment.CenterStart))
                    SilkText(stringResource(R.string.player_dial_forward), Modifier.align(Alignment.CenterEnd))
                    PlayerDial(
                        viewModel,
                        positionState,
                        diameter = minOf(height * 0.4f, width - 56.dp).coerceIn(200.dp, 340.dp),
                    )
                }
                SkipKeys(viewModel, positionState)
                Spacer(Modifier.height(Spacing.m))
                SpeedAndContinuous(viewModel)
            }
        }
    }
}

@Composable
private fun PlayerHeader(viewModel: MainViewModel, onCollapse: () -> Unit) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse, modifier = Modifier.size(MinTouchTarget)) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.player_collapse),
                modifier = Modifier.size(30.dp),
                tint = DeviceColors.Silk,
            )
        }
        Spacer(Modifier.weight(1f))
        Lamp(on = isPlaying)
        Spacer(Modifier.width(Spacing.xs))
        SilkText(stringResource(if (isPlaying) R.string.player_status_playing else R.string.player_status_paused))
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(MinTouchTarget))
    }
}

/** 番組名・放送日時・目盛り・経過時間を映す窓。 */
@Composable
private fun ProgramWindow(viewModel: MainViewModel, positionState: PlayerPositionState) {
    val metadata by viewModel.mediaMetadata.collectAsState()
    val stations by viewModel.stationUiState.collectAsState()
    val duration by viewModel.playbackDuration.collectAsState()
    val position by viewModel.playbackPosition.collectAsState()
    val shown = positionState.target ?: position.toFloat()

    val headline = remember(metadata, stations) {
        val program = metadata?.program()
        if (program == null) {
            metadata?.artist?.toString().orEmpty()
        } else {
            val station = (stations as? UiState.Success)?.data?.find { it.id == program.stationId }?.name
                ?: program.stationId
            "$station ${formatBroadcastStart(program)}".trim()
        }
    }

    LcdWindow(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m)) {
            Text(
                text = headline,
                style = LcdType.small,
                color = DeviceColors.LcdInkDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.xs))
            val title = metadata?.title?.toString() ?: stringResource(R.string.player_loading_title)
            Text(
                text = title,
                // 長い番組名は小さい文字で 2 行に収める
                style = if (title.length <= 9) LcdType.display else LcdType.time.copy(lineHeight = LcdType.title.lineHeight * 1.15f),
                minLines = 1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.m))
            PositionScale(
                positionMs = { shown },
                durationMs = duration,
                onScrubStart = { positionState.start(shown) },
                onScrub = positionState::moveTo,
                onScrubEnd = positionState::commit,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = formatTime(shown.toLong()), style = LcdType.body)
                Text(text = formatTime(duration), style = LcdType.body)
            }
        }
    }
}

@Composable
private fun PlayerDial(viewModel: MainViewModel, positionState: PlayerPositionState, diameter: Dp) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    val position by viewModel.playbackPosition.collectAsState()
    val duration by viewModel.playbackDuration.collectAsState()
    val shown = positionState.target ?: position.toFloat()

    // 位置は 0.5 秒ごとに届くので、間をつないで滑らかに回す。指で回している間は遅らせない
    var previous by remember { mutableStateOf(shown) }
    val animated = animateFloatAsState(
        targetValue = shown,
        animationSpec = when {
            positionState.holding -> snap()
            abs(shown - previous) < 3_000f -> tween(500, easing = LinearEasing)
            else -> tween(450)
        },
        label = "dial",
    )
    LaunchedEffect(shown) { previous = shown }

    JogDial(
        positionMs = { animated.value },
        isPlaying = isPlaying,
        enabled = duration > 0,
        diameter = diameter,
        onJogStart = { positionState.start(shown) },
        onJog = { degrees ->
            positionState.moveTo(jogPosition(positionState.target ?: shown, degrees, duration))
        },
        onJogEnd = positionState::commit,
        onPlayPause = { viewModel.playPause() },
    )
}

/** スキップ: 左 3 つが戻し(60/30/15 秒)、右 3 つが送り(60 秒/2 分/3 分)。 */
@Composable
private fun SkipKeys(viewModel: MainViewModel, positionState: PlayerPositionState) {
    val position by viewModel.playbackPosition.collectAsState()
    val duration by viewModel.playbackDuration.collectAsState()

    fun skip(seconds: Int) {
        if (seconds > 0) viewModel.skipForward(seconds) else viewModel.skipBackward(-seconds)
        val from = positionState.target ?: position.toFloat()
        val limit = if (duration > 0) duration.toFloat() else Float.MAX_VALUE
        positionState.show((from + seconds * 1000f).coerceIn(0f, limit))
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        listOf(listOf(-60, -30, -15), listOf(60, 120, 180)).forEach { group ->
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                SilkText(
                    stringResource(if (group.first() < 0) R.string.player_dial_back else R.string.player_dial_forward),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    group.forEach { seconds ->
                        SkipKey(seconds = seconds, onClick = { skip(seconds) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SkipKey(seconds: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val amount = abs(seconds)
    val description = stringResource(
        if (seconds > 0) R.string.player_skip_forward else R.string.player_skip_back,
        amount,
    )
    DeviceKey(
        action = KeyAction.Press(onClick),
        ivory = true,
        modifier = modifier
            .heightIn(min = 54.dp)
            .semantics { contentDescription = description },
    ) {
        KeyLabel(
            text = if (amount >= 120) {
                stringResource(R.string.player_skip_minutes, amount / 60)
            } else {
                stringResource(R.string.player_skip_seconds, amount)
            },
        )
    }
}

/** 再生速度のキーと、連続再生のスイッチ。 */
@Composable
private fun SpeedAndContinuous(viewModel: MainViewModel) {
    val speed by viewModel.playbackSpeed.collectAsState()
    val continuousPlay by viewModel.continuousPlay.collectAsState()
    val continuousLabel = stringResource(R.string.player_continuous)
    val switchState = stringResource(if (continuousPlay) R.string.player_on else R.string.player_off)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpeedKey(speed = speed, onSpeedSelected = viewModel::setPlaybackSpeed)
        SilkText(
            text = continuousLabel,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Spacing.s),
            textAlign = TextAlign.End,
            maxLines = 2,
        )
        DeviceSwitch(
            checked = continuousPlay,
            onCheckedChange = viewModel::setContinuousPlay,
            modifier = Modifier.semantics {
                contentDescription = continuousLabel
                stateDescription = switchState
            },
        )
    }
}

@Composable
private fun SpeedKey(speed: Float, onSpeedSelected: (Float) -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.player_speed)
    val speedText = stringResource(R.string.player_speed_value, speed.toString())

    Box {
        DeviceKey(
            action = KeyAction.Press { menuExpanded = true },
            modifier = Modifier
                .heightIn(min = 52.dp)
                .semantics { contentDescription = "$label $speedText" },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Text(stringResource(R.string.player_speed_short), style = MaterialTheme.typography.labelMedium)
                Text(speedText, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            PlaybackSpeeds.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_speed_value, option.toString())) },
                    modifier = if (option == speed) {
                        Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                    } else {
                        Modifier
                    },
                    onClick = {
                        onSpeedSelected(option)
                        menuExpanded = false
                    },
                )
            }
        }
    }
}

// ────────────────────────────────────────────────────────────
// 表示用の変換
// ────────────────────────────────────────────────────────────

/** 再生中の番組。サービスが付けた extras から取り出す(再生開始直後はまだ無い)。 */
private fun MediaMetadata.program(): AirkastProgram? = extras?.let { bundle ->
    bundle.classLoader = AirkastProgram::class.java.classLoader
    bundle.getParcelableCompat<AirkastProgram>(PlayerCommands.KEY_PROGRAM)
}

/** 「12/20(日) 01:00」のような放送開始日時。 */
private fun formatBroadcastStart(program: AirkastProgram): String = runCatching {
    SimpleDateFormat("M/d(E) HH:mm", Locale.JAPAN).format(radikoTimestampFormat().parse(program.startTime)!!)
}.getOrDefault("")

internal fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}
