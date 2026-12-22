package com.example.airkast.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.airkast.MainViewModel
import com.example.airkast.R
import com.example.airkast.favorites.FavoritesViewModel
import com.example.airkast.ui.components.DeviceKey
import com.example.airkast.ui.components.DownloadChunkSizeDialog
import com.example.airkast.ui.components.FullPlayer
import com.example.airkast.ui.components.KeyAction
import com.example.airkast.ui.components.KeyLabel
import com.example.airkast.ui.components.MiniPlayer
import com.example.airkast.ui.components.SilkText
import com.example.airkast.ui.components.devicePaint
import com.example.airkast.ui.components.isPlayerVisible
import com.example.airkast.ui.components.rememberPlayerPositionState
import com.example.airkast.ui.screens.DownloadsScreen
import com.example.airkast.ui.screens.FavoritesScreen
import com.example.airkast.ui.screens.FindProgramsScreen
import com.example.airkast.ui.theme.AirkastMotion
import com.example.airkast.ui.theme.BodyMargin
import com.example.airkast.ui.theme.DeviceColors
import com.example.airkast.ui.theme.MinTouchTarget
import com.example.airkast.ui.theme.Spacing
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import kotlinx.coroutines.launch

/** タブの名前。並び順は `TAB_FAVORITES` / `TAB_FIND` / `TAB_DOWNLOADS` の番号と同じ。 */
private val TabLabels = listOf(R.string.nav_favorites, R.string.nav_find, R.string.nav_downloads)

/** アプリ全体のシェル: 塗装した筐体に、画面名・表示窓・ミニプレーヤー・タブのキーを並べ、上に全画面のプレーヤーを重ねる。 */
@Composable
fun MainApp(
    viewModel: MainViewModel,
    favoritesViewModel: FavoritesViewModel,
    openTabRequest: String?,
    onOpenTabHandled: () -> Unit,
) {
    var tabIndex by rememberSaveable { mutableStateOf(tabIndexForExtra(openTabRequest)) }
    var showChunkSizeDialog by remember { mutableStateOf(false) }
    var playerExpanded by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // 通知タップなどで開くタブが指定されたら切り替える(処理したら要求を消す)
    LaunchedEffect(openTabRequest) {
        if (openTabRequest != null) {
            tabIndex = tabIndexForExtra(openTabRequest)
            onOpenTabHandled()
        }
    }

    // 自動DL を ON にする操作の直前に通知権限を確認し、拒否されたら設定へ誘導する
    val scope = rememberCoroutineScope()
    val deniedMessage = stringResource(R.string.notification_denied)
    val settingsLabel = stringResource(R.string.open_notification_settings)
    val ensureNotificationPermission = rememberNotificationPermissionGate(
        onDenied = {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = deniedMessage,
                    actionLabel = settingsLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            }
        },
    )

    // メッセージはキューに積む(表示中でも次のメッセージの受信を止めない)
    LaunchedEffect(viewModel) {
        viewModel.userMessage.collect { message ->
            launch { snackbarHostState.showSnackbar(message) }
        }
    }

    val playerVisible = isPlayerVisible(viewModel)
    val positionState = rememberPlayerPositionState(viewModel)
    LaunchedEffect(playerVisible) { if (!playerVisible) playerExpanded = false }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .devicePaint(),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = DeviceColors.Silk,
            topBar = {
                DeviceHeader(
                    title = stringResource(TabLabels[tabIndex]),
                    onDownloadSettingsClick = { showChunkSizeDialog = true },
                    onLicensesClick = {
                        context.startActivity(Intent(context, OssLicensesMenuActivity::class.java))
                    },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                DeviceFooter(
                    tabIndex = tabIndex,
                    onTabSelected = { tabIndex = it },
                    miniPlayer = if (playerVisible) {
                        { modifier -> MiniPlayer(viewModel, positionState, { playerExpanded = true }, modifier) }
                    } else {
                        null
                    },
                )
            },
        ) { innerPadding ->
            AnimatedContent(
                targetState = tabIndex,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = BodyMargin),
                transitionSpec = { fadeIn(AirkastMotion.effects()) togetherWith fadeOut(AirkastMotion.effects()) },
                label = "tabContent",
            ) { tab ->
                when (tab) {
                    TAB_FAVORITES -> FavoritesScreen(
                        favoritesViewModel = favoritesViewModel,
                        mainViewModel = viewModel,
                        onBeforeEnableAutoDownload = ensureNotificationPermission,
                    )
                    TAB_FIND -> FindProgramsScreen(
                        viewModel = viewModel,
                        favoritesViewModel = favoritesViewModel,
                        onBeforeEnableAutoDownload = ensureNotificationPermission,
                    )
                    else -> DownloadsScreen(viewModel)
                }
            }
        }

        AnimatedVisibility(
            visible = playerExpanded && playerVisible,
            enter = slideInVertically(AirkastMotion.spatial()) { it },
            exit = slideOutVertically(AirkastMotion.spatial()) { it },
        ) {
            FullPlayer(
                viewModel = viewModel,
                positionState = positionState,
                onCollapse = { playerExpanded = false },
            )
        }
    }

    if (showChunkSizeDialog) {
        DownloadChunkSizeDialog(
            currentChunkSize = viewModel.downloadChunkSize.collectAsState().value,
            onChunkSizeSelected = { viewModel.setDownloadChunkSize(it) },
            onDismiss = { showChunkSizeDialog = false },
        )
    }
}

/** 画面名の刻印と、設定のメニュー。 */
@Composable
private fun DeviceHeader(
    title: String,
    onDownloadSettingsClick: () -> Unit,
    onLicensesClick: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = BodyMargin + Spacing.xs, end = BodyMargin - Spacing.s)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SilkText(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.menu_more),
                    tint = DeviceColors.Silk,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_download_settings)) },
                    onClick = {
                        menuExpanded = false
                        onDownloadSettingsClick()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_licenses)) },
                    onClick = {
                        menuExpanded = false
                        onLicensesClick()
                    },
                )
            }
        }
    }
}

/** ミニプレーヤーと、3 つのタブのキー。横向きでは番組の窓を広く取るため 1 段に並べる。 */
@Composable
private fun DeviceFooter(
    tabIndex: Int,
    onTabSelected: (Int) -> Unit,
    miniPlayer: (@Composable (Modifier) -> Unit)?,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = BodyMargin, vertical = Spacing.m),
    ) {
        if (maxWidth >= 600.dp) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                miniPlayer?.invoke(Modifier.weight(1f))
                TabKeys(tabIndex, onTabSelected, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                miniPlayer?.invoke(Modifier)
                TabKeys(tabIndex, onTabSelected)
            }
        }
    }
}

@Composable
private fun TabKeys(tabIndex: Int, onTabSelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        TabLabels.forEachIndexed { index, label ->
            DeviceKey(
                action = KeyAction.Select(index == tabIndex, Role.Tab) { onTabSelected(index) },
                ivory = index == tabIndex,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
            ) {
                KeyLabel(stringResource(label))
            }
        }
    }
}
