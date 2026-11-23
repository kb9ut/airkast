# ダウンロード済み番組の連続再生 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** ダウンロード済みの番組を、1回終わったらダウンロードした順で次の回へ自動で続けて再生する。

**Architecture:** `PlayerService` が `STATE_ENDED` のたびにダウンロードフォルダを見直し、今のファイルの直後(`lastModified` が次に新しい)のファイルを `playFile` で再生する。連続再生の ON/OFF と倍速は `PlaybackSettings`(`SharedPreferences` の薄いラッパー)に保存し、Service と ViewModel の両方が読む。UI は展開プレーヤーにトグルを1つ足す。

**Tech Stack:** Kotlin, Media3 ExoPlayer, Jetpack Compose Material3, JUnit4 / MockK / Robolectric

**Spec:** `docs/superpowers/specs/2026-11-23-continuous-playback-design.md`

## Global Constraints

- 対象は `airkast_app/` のみ。UI 文言・ドキュメントは日本語。
- テストは JUnit4。`useJUnitPlatform()` は有効にしない。
- `MainViewModel` ↔ `PlayerService` のコマンド名・Bundle キーは `PlayerCommands.kt` に集約する(今回は新コマンド不要:設定は `SharedPreferences` で共有する)。
- UI 変更は `ui/` 以下。`MainViewModel` の既存公開名(`setPlaybackSpeed` 等)は変えない。
- `SharedPreferences` 名は既存と同じ `"airkast_prefs"`。キーは `"continuous_play"`(Boolean, 既定 `true`)と `"playback_speed"`(Float, 既定 `1.0f`)。
- 次の回 = 今のファイルより後にダウンロードした(`lastModified` が大きい)ファイルのうち最も古いもの。無ければ止まる。
- ビルド: `cd airkast_app && ./gradlew testDebugUnitTest assembleDebug`(JDK 17 / Android Studio の JBR)。

## Review Focus

1. 他アプリ(Spotify 等)に音声フォーカスを奪われて一時停止 → 次へ進まず、設定も残る(`STATE_ENDED` でのみ進む。実機で手動確認)。
2. ストリーミング再生(`currentFilePath == null`)が終わった → 次へ進まない(Task 3 のテスト)。
3. `lastModified` が同じファイルが2つある(秒単位の FS) → 名前順で決定的に進み、同じ回を繰り返したり飛ばしたりしない(Task 1 のテスト)。
4. 再生中のファイルが削除された → 次へ進まない(Task 1 のテスト)。
5. お気に入りタブから再生を始めた(番組 ID がファイル名と違う) → ファイルパスで判定するので同じ規則で進む(Task 3 のテストでパスだけを渡す)。

---

### Task 1: 次の回の判定とファイルからの番組情報(共有化)

**Files:**
- Create: `airkast_app/app/src/main/java/com/example/airkast/DownloadedEpisodes.kt`
- Modify: `airkast_app/app/src/main/java/com/example/airkast/ui/screens/DownloadsScreen.kt`(private `programForFile` を削除し、新関数を使う)
- Test: `airkast_app/app/src/test/java/com/example/airkast/DownloadedEpisodesTest.kt`

**Interfaces:**
- Produces:
  - `internal fun nextDownloadedFile(files: List<File>, current: File): File?`
  - `internal fun programForDownloadedFile(file: File, programMap: Map<String, AirkastProgram> = emptyMap()): AirkastProgram`(`DownloadsScreen.programForFile` の中身をそのまま移す)

- [ ] **Step 1: 失敗するテストを書く**(`TemporaryFolder` で実ファイルを作り `setLastModified` で順序を決める)

```kotlin
@Test fun nextIsTheFileDownloadedRightAfterCurrent()      // a(1000), b(2000), c(3000), current=a → b
@Test fun returnsNullForTheNewestDownload()               // current=c → null
@Test fun orderIgnoresListOrder()                         // files を逆順で渡しても current=a → b
@Test fun sameLastModifiedFallsBackToNameOrder()          // x(1000), y(1000), z(2000): current=x → y, current=y → z
@Test fun returnsNullWhenCurrentFileNoLongerExists()      // current を削除 → null
@Test fun programForDownloadedFile_parsesNewFormat()      // "TBS_アフター6_20260124220000_20260124230000.m4a"
    // → id == ファイル名, stationId "TBS", title "アフター6", startTime/endTime 一致,
    //   performer == "TBS | 01/24 | 22:00 - 23:00"
```

- [ ] **Step 2: 失敗を確認** — `./gradlew testDebugUnitTest --tests "com.example.airkast.DownloadedEpisodesTest"` → コンパイルエラー(関数未定義)
- [ ] **Step 3: 実装** — `nextDownloadedFile`: `current` が存在しなければ null。`current` 自身を除き、`(lastModified, name)` の組で `current` より大きいもののうち最小を返す。`programForDownloadedFile` は既存ロジックを移動。`DownloadsScreen` は `programForDownloadedFile(file, programMap)` を呼ぶ。
- [ ] **Step 4: 通過を確認** — 同コマンドで PASS
- [ ] **Step 5: コミット** — `refactor: Share downloaded-file program parsing and add next-episode lookup`

### Task 2: 再生設定の保存 (`PlaybackSettings`)

**Files:**
- Create: `airkast_app/app/src/main/java/com/example/airkast/PlaybackSettings.kt`
- Test: `airkast_app/app/src/test/java/com/example/airkast/PlaybackSettingsTest.kt`

**Interfaces:**
- Produces:
  - `class PlaybackSettings(private val prefs: SharedPreferences)` + `constructor(context: Context)`(`"airkast_prefs"` を開く)
  - `var continuousPlay: Boolean`(既定 `true`、キー `"continuous_play"`)
  - `var playbackSpeed: Float`(既定 `1.0f`、キー `"playback_speed"`)

- [ ] **Step 1: 失敗するテストを書く**(`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [34])`, `RuntimeEnvironment.getApplication()` の実 `SharedPreferences`)

```kotlin
@Test fun defaultsAreContinuousOnAndNormalSpeed()   // continuousPlay == true, playbackSpeed == 1.0f
@Test fun valuesSurviveANewInstance()               // false / 1.5f を書き、新しい PlaybackSettings(context) で読むと false / 1.5f
```

- [ ] **Step 2: 失敗を確認** — `--tests "com.example.airkast.PlaybackSettingsTest"` → コンパイルエラー
- [ ] **Step 3: 実装**(書き込みは `apply()`)
- [ ] **Step 4: 通過を確認**
- [ ] **Step 5: コミット** — `feat: Persist continuous-play and playback speed settings`

### Task 3: `PlayerService` で次の回へ進む・倍速を保存/復元

**Files:**
- Modify: `airkast_app/app/src/main/java/com/example/airkast/service/PlayerService.kt`
- Test: `airkast_app/app/src/test/java/com/example/airkast/PlayerServiceLogicTest.kt`

**Interfaces:**
- Consumes: `nextDownloadedFile`, `programForDownloadedFile`(Task 1)、`PlaybackSettings`(Task 2)
- Produces: `PlayerService.nextFileToPlay(continuousPlay: Boolean, currentFilePath: String?, files: List<File>): File?`(companion, `internal`)

- [ ] **Step 1: 失敗するテストを書く**(`TemporaryFolder` + `setLastModified`)

```kotlin
@Test fun nextFileToPlay_returnsNextWhenContinuousIsOn()    // (true, a.path, [a,b]) → b
@Test fun nextFileToPlay_returnsNullWhenContinuousIsOff()   // (false, a.path, [a,b]) → null
@Test fun nextFileToPlay_returnsNullForStreaming()          // (true, null, [a,b]) → null
```

- [ ] **Step 2: 失敗を確認** — `--tests "com.example.airkast.PlayerServiceLogicTest"` → コンパイルエラー
- [ ] **Step 3: 実装**
  - companion に `nextFileToPlay`(OFF または path が null なら null、それ以外は `nextDownloadedFile(files, File(path))`)。
  - `onCreate` で `playbackSettings = PlaybackSettings(this)` を作り、`exoPlayer.setPlaybackSpeed(playbackSettings.playbackSpeed)` を適用。
  - リスナーに `onPlaybackParametersChanged` を追加し `playbackSettings.playbackSpeed = it.speed` を保存。
  - `STATE_ENDED` の既存処理(位置クリア・保存 Job 停止)の後に `playNextIfContinuous()`: `getExternalFilesDir("downloads")` の `.m4a` 一覧で `nextFileToPlay(playbackSettings.continuousPlay, currentFilePath, files)` を求め、見つかれば `serviceScope.launch { playFile(next.absolutePath, programForDownloadedFile(next)) }`(リスナー内での再入を避けるため launch)。
- [ ] **Step 4: 通過を確認** — 同コマンドと `--tests "com.example.airkast.ServiceLifecycleRobolectricTest"` が PASS
- [ ] **Step 5: コミット** — `feat: Continue to the next downloaded episode when one ends`

### Task 4: 連続再生トグル (ViewModel + 展開プレーヤー)

**Files:**
- Modify: `airkast_app/app/src/main/java/com/example/airkast/MainViewModel.kt`
- Modify: `airkast_app/app/src/main/java/com/example/airkast/ui/components/Player.kt`(`ExpandedControls` の再生ボタン右の `Spacer(Modifier.weight(1f))` を `Box(weight(1f), contentAlignment = CenterEnd)` + トグルに)
- Modify: `airkast_app/app/src/main/res/values/strings.xml`
- Test: `airkast_app/app/src/test/java/com/example/airkast/MainViewModelContinuousPlayTest.kt`

**Interfaces:**
- Consumes: `PlaybackSettings`(Task 2)
- Produces: `MainViewModel.continuousPlay: StateFlow<Boolean>`, `MainViewModel.setContinuousPlay(enabled: Boolean)`

- [ ] **Step 1: 失敗するテストを書く**(セットアップは `MainViewModelBugfixTest` と同じ形:relaxed な `app` / `prefs` の MockK、`connectToPlayerService` を空で上書き。`prefs.getBoolean(any(), any())` は `secondArg()` を返し、`prefs.edit()` は relaxed な `editor` を返す)

```kotlin
@Test fun continuousPlay_defaultsToOn()             // viewModel.continuousPlay.value == true
@Test fun setContinuousPlay_updatesStateAndSaves()  // setContinuousPlay(false) → value == false,
                                                    // verify { editor.putBoolean("continuous_play", false) }
```

- [ ] **Step 2: 失敗を確認** — `--tests "com.example.airkast.MainViewModelContinuousPlayTest"` → コンパイルエラー
- [ ] **Step 3: 実装**
  - `MainViewModel`: `PlaybackSettings(getApplication())` を持ち、`continuousPlay` を初期値に読み込み、`setContinuousPlay` で更新と保存。
  - `strings.xml`: `player_continuous` = `連続再生`, `player_on` = `オン`, `player_off` = `オフ`。
  - `Player.kt`: `ContinuousPlayToggle(enabled: Boolean, onChange: (Boolean) -> Unit)` を `SpeedSelector` と同じピル形(`PillShape`, `heightIn(min = MinTouchTarget)`)で。ON は `secondaryContainer`、OFF は `surfaceContainerLow` と `onSurfaceVariant`。アイコン `Icons.AutoMirrored.Filled.PlaylistPlay` + 文言「連続再生」。`Surface(checked = …, onCheckedChange = …)` を使い、`stateDescription` にオン/オフ。
- [ ] **Step 4: 通過を確認** — 同コマンドと `./gradlew testDebugUnitTest` 全体が PASS
- [ ] **Step 5: コミット** — `feat: Add continuous-play toggle to the expanded player`

### Task 5: ドキュメントと最終確認

**Files:**
- Modify: `CLAUDE.md`(「機能 › 再生」に連続再生の仕様1〜2行、アーキテクチャ表に `DownloadedEpisodes.kt` / `PlaybackSettings.kt`、既知の課題に「まとめてダウンロードすると変換が早く終わった回が先に並ぶ」)

- [ ] **Step 1: 更新**
- [ ] **Step 2: 確認** — `cd airkast_app && ./gradlew testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL
- [ ] **Step 3: コミット** — `docs: Describe continuous playback in CLAUDE.md`
