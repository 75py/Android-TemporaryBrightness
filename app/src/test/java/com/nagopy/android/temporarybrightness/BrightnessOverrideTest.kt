package com.nagopy.android.temporarybrightness

import android.app.Application
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.SeekBar
import androidx.preference.PreferenceManager
import com.nagopy.android.overlayviewmanager.OverlayTouchMode
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import com.nagopy.android.overlayviewmanager.internal.OverlayWindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BrightnessOverrideTest {

    private val windowManager = FakeWindowManager()

    private lateinit var application: Application
    private lateinit var userSettings: UserSettings
    private lateinit var brightnessOverride: BrightnessOverride

    @Before
    fun setUp() {
        // Robolectric creates an application for each test, but the library accepts one per process
        OverlayViewManager::class.java.getDeclaredField("instance").apply {
            isAccessible = true
            set(null, null)
        }
        ShadowSettings.setCanDrawOverlays(true)
        application = RuntimeEnvironment.getApplication()
        OverlayViewManager.init(application)
        OverlayWindowManager.setApplicationInstance(windowManager)
        userSettings = UserSettings(PreferenceManager.getDefaultSharedPreferences(application))
        brightnessOverride = BrightnessOverride(
            application, userSettings, Handler(Looper.getMainLooper()), OverlayViewManager.getInstance()
        )
    }

    @Test
    fun start_withoutPermission_doesNotRegisterTheReceiver() {
        ShadowSettings.setCanDrawOverlays(false)

        assertFalse(brightnessOverride.startOverride())

        assertFalse(brightnessOverride.isEnabled())
        assertEquals(0, screenOffReceivers())
    }

    @Test
    fun stop_afterFailedStop_stopsWithoutUnregisteringTwice() {
        brightnessOverride.startOverride()

        windowManager.failHide = true
        brightnessOverride.stopOverride()
        assertTrue(brightnessOverride.isEnabled())
        assertEquals(1, screenOffReceivers())

        windowManager.failHide = false
        brightnessOverride.stopOverride()
        assertFalse(brightnessOverride.isEnabled())
        assertEquals(0, screenOffReceivers())

        brightnessOverride.stopOverride()
        assertEquals(0, screenOffReceivers())
    }

    @Test
    fun fade_makesTheOverlayTransparentAndUntouchable() {
        brightnessOverride.startOverride()

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))

        assertEquals(OverlayTouchMode.PASS_THROUGH, brightnessOverride.overlayView.spec.touchMode)
        assertEquals(0f, brightnessOverride.overlayView.spec.alpha, 0f)
        assertTrue(brightnessOverride.isEnabled())
    }

    @Test
    fun fade_keepsTheSeekBarVisibleWhileItStillTakesTouches() {
        brightnessOverride.startOverride()

        windowManager.failUpdate = true
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        windowManager.failUpdate = false
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))

        assertEquals(OverlayTouchMode.INTERACTIVE, brightnessOverride.overlayView.spec.touchMode)
        assertEquals(1f, brightnessOverride.overlayView.view.alpha, 0f)
        assertEquals(0.8f, brightnessOverride.overlayView.spec.alpha, 0f)
    }

    @Test
    fun start_appliesTheSavedBrightnessAfterFailedUpdate() {
        brightnessOverride.startOverride()
        windowManager.failUpdate = true
        brightnessOverride.onProgressChanged(SeekBar(application), 51, true)
        windowManager.failUpdate = false
        brightnessOverride.stopOverride()

        brightnessOverride.startOverride()

        assertEquals(0.2f, windowManager.lastParams!!.screenBrightness, 0.001f)
    }

    @Test
    fun fade_waitsUntilTheSeekBarIsReleased() {
        brightnessOverride.startOverride()

        brightnessOverride.onStartTrackingTouch(SeekBar(application))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        assertEquals(OverlayTouchMode.INTERACTIVE, brightnessOverride.overlayView.spec.touchMode)
        assertEquals(0.8f, brightnessOverride.overlayView.spec.alpha, 0f)

        brightnessOverride.onStopTrackingTouch(SeekBar(application))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals(OverlayTouchMode.PASS_THROUGH, brightnessOverride.overlayView.spec.touchMode)
        assertEquals(0f, brightnessOverride.overlayView.spec.alpha, 0f)
    }

    @Test
    fun start_showsTheSeekBarAgainAfterItFaded() {
        brightnessOverride.startOverride()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))

        brightnessOverride.startOverride()

        assertEquals(OverlayTouchMode.INTERACTIVE, brightnessOverride.overlayView.spec.touchMode)
        assertEquals(0.8f, brightnessOverride.overlayView.spec.alpha, 0f)
        assertEquals(1f, brightnessOverride.overlayView.view.alpha, 0f)
        assertEquals(1, screenOffReceivers())
    }

    @Test
    fun start_fadesEvenIfTheLastTouchNeverEnded() {
        brightnessOverride.startOverride()
        brightnessOverride.onStartTrackingTouch(SeekBar(application))
        brightnessOverride.stopOverride()

        brightnessOverride.startOverride()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))

        assertEquals(OverlayTouchMode.PASS_THROUGH, brightnessOverride.overlayView.spec.touchMode)
    }

    @Test
    fun seekBar_changesTheBrightnessAtOnce() {
        assertTrue(brightnessOverride.startOverride())

        brightnessOverride.onProgressChanged(SeekBar(application), 51, true)

        assertEquals(0.2f, windowManager.lastParams!!.screenBrightness, 0.001f)
    }

    @Test
    fun screenOff_stopsTheOverride() {
        brightnessOverride.startOverride()

        application.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(brightnessOverride.isEnabled())
        assertEquals(0, screenOffReceivers())
    }

    private fun screenOffReceivers() =
        shadowOf(application).getReceiversForIntent(Intent(Intent.ACTION_SCREEN_OFF)).size

    private class FakeWindowManager : OverlayWindowManager() {
        var failUpdate = false
        var failHide = false
        var lastParams: WindowManager.LayoutParams? = null

        override fun show(view: View, params: WindowManager.LayoutParams) {
            lastParams = params
        }

        override fun update(view: View, params: WindowManager.LayoutParams) {
            if (failUpdate) throw IllegalStateException("update")
            lastParams = params
        }

        override fun hide(view: View) {
            if (failHide) throw IllegalStateException("hide")
        }
    }
}
