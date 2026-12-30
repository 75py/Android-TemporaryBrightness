package com.nagopy.android.temporarybrightness

import android.content.Context
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(application = TemporaryBrightnessTileServiceTest.TestApp::class)
class TemporaryBrightnessTileServiceTest {

    /** The library accepts one application per process, and Robolectric creates one for each test. */
    class TestApp : App() {
        override fun attachBaseContext(base: Context) {
            resetOverlayViewManager()
            super.attachBaseContext(base)
        }
    }

    @Before
    fun setUp() {
        ShadowSettings.setCanDrawOverlays(true)
    }

    @After
    fun tearDown() {
        resetOverlayViewManager()
    }

    @Test
    fun recreatedService_canStopTheOverrideThatIsStillShown() {
        // The system destroys the tile service some time after Quick Settings is closed, and creates
        // another one when the panel opens again. Robolectric cannot destroy a TileService.
        val first = Robolectric.buildService(TemporaryBrightnessTileService::class.java).create()
        assertTrue(first.get().brightnessOverride.startOverride())

        val second = Robolectric.buildService(TemporaryBrightnessTileService::class.java).create()
        assertTrue(second.get().brightnessOverride.isEnabled())

        second.get().brightnessOverride.stopOverride()
        assertFalse(first.get().brightnessOverride.isEnabled())
    }

    private companion object {
        fun resetOverlayViewManager() {
            OverlayViewManager::class.java.getDeclaredField("instance").apply {
                isAccessible = true
                set(null, null)
            }
        }
    }
}
