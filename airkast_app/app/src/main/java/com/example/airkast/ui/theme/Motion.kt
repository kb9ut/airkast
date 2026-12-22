package com.example.airkast.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/**
 * モーショントークン。
 *  - spatial: 位置・サイズ。わずかに弾む(ツマミ・スイッチなど、重さのある部品)。
 *  - effects: 色・透明度・進捗値。弾まない。
 */
object AirkastMotion {
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> effects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)
}
