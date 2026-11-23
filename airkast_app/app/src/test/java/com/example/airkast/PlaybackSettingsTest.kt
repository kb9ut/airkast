package com.example.airkast

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestAirkastApplication::class)
class PlaybackSettingsTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun defaultsAreContinuousOnAndNormalSpeed() {
        val settings = PlaybackSettings(context)

        assertTrue(settings.continuousPlay)
        assertEquals(1.0f, settings.playbackSpeed, 0f)
    }

    @Test
    fun valuesSurviveANewInstance() {
        PlaybackSettings(context).apply {
            continuousPlay = false
            playbackSpeed = 1.5f
        }

        val reloaded = PlaybackSettings(context)

        assertFalse(reloaded.continuousPlay)
        assertEquals(1.5f, reloaded.playbackSpeed, 0f)
    }
}
