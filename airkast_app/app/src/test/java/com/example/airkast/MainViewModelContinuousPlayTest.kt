package com.example.airkast

import android.app.Application
import android.content.SharedPreferences
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelContinuousPlayTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var editor: SharedPreferences.Editor
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        val client = mockk<AirkastClient>(relaxed = true)
        coEvery { client.auth1() } throws RuntimeException("no network in test")

        editor = mockk(relaxed = true)
        every { editor.putBoolean(any(), any()) } returns editor
        val prefs = mockk<SharedPreferences>(relaxed = true)
        every { prefs.getString(any(), any()) } answers { secondArg() }
        every { prefs.getFloat(any(), any()) } answers { secondArg() }
        every { prefs.getInt(any(), any()) } answers { secondArg() }
        every { prefs.getBoolean(any(), any()) } answers { secondArg() }
        every { prefs.edit() } returns editor

        val app = mockk<AirkastApplication>(relaxed = true)
        every { app.airkastClient } returns client
        every { app.getSharedPreferences(any(), any()) } returns prefs
        every { app.getExternalFilesDir("downloads") } returns tempFolder.newFolder("downloads")

        // PlayerService への接続 (Media3) は JVM テストでは行えないので何もしない
        viewModel = object : MainViewModel(app as Application) {
            override fun connectToPlayerService() {}
        }
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun continuousPlay_defaultsToOn() {
        assertTrue(viewModel.continuousPlay.value)
    }

    @Test
    fun setContinuousPlay_updatesStateAndSaves() {
        viewModel.setContinuousPlay(false)

        assertFalse(viewModel.continuousPlay.value)
        verify { editor.putBoolean("continuous_play", false) }
    }
}
