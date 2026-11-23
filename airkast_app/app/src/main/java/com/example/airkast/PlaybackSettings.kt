package com.example.airkast

import android.content.Context
import android.content.SharedPreferences

/**
 * 再生の設定 (連続再生の ON/OFF・倍速)。`MainViewModel` と `PlayerService` が同じ
 * `SharedPreferences` を読み書きするので、どちらで変えても他方の次の読み取りに反映される。
 */
class PlaybackSettings(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

    /** 1回終わったら、次にダウンロードした回を続けて再生するか。 */
    var continuousPlay: Boolean
        get() = prefs.getBoolean(KEY_CONTINUOUS_PLAY, true)
        set(value) = prefs.edit().putBoolean(KEY_CONTINUOUS_PLAY, value).apply()

    /** 再生速度。サービスが作り直されても引き継ぐために保存する。 */
    var playbackSpeed: Float
        get() = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_PLAYBACK_SPEED, value).apply()

    private companion object {
        const val PREFS_NAME = "airkast_prefs"
        const val KEY_CONTINUOUS_PLAY = "continuous_play"
        const val KEY_PLAYBACK_SPEED = "playback_speed"
    }
}
