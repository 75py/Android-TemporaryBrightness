package com.nagopy.android.temporarybrightness.update

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Each test uses the version that is on Google Play now and then installs the new one over it, like Google Play does.
 * What a person has set up must still be there.
 */
@RunWith(AndroidJUnit4::class)
class UpdateTest : UpdateDevice() {
    private var normal = 0f

    /** With the permission, the tile and a brightness that is not the first value of the app. */
    @Before
    fun setUpThePublishedVersion() {
        installPublished()
        shell("appops set $APP SYSTEM_ALERT_WINDOW allow")
        shell("cmd statusbar add-tile $TILE")
        normal = brightness()
        tapTile()
        waitForBrightness("192 of 255, the first value") { abs(it - 192 / 255f) < 0.02f }
        // While the panel is still closing, a swipe can miss the bar, and the bar leaves after 5 seconds.
        for (attempt in 1..4) {
            swipeToDark()
            if (brightness() < 0.2f) break
            switchTo(on = false)
            switchTo(on = true)
        }
        waitForBrightness("dark") { it < 0.2f }
        assertTrue("The bar is still there", device.wait(Until.gone(SLIDER), TIMEOUT))
    }

    @After
    fun removeTheTile() {
        shell("cmd statusbar collapse")
        shell("cmd statusbar remove-tile $TILE")
    }

    @Test
    fun brightnessTileAndPermissionStay() {
        val chosen = brightness()
        tapTile()
        waitForBrightness("back to $normal") { abs(it - normal) < 0.01f }
        openTiles()
        screenshot("before")
        shell("cmd statusbar collapse")

        update()
        openTiles()
        screenshot("after")
        tap(TILE_BUTTON)
        waitForBrightness("the last choice, $chosen") { abs(it - chosen) < 0.02f }
        tapTile()
        waitForBrightness("back to $normal") { abs(it - normal) < 0.01f }

        openApp()
        find(By.text("How to set up"))
        // Up to 1.0.7, the text is the button itself. With Compose, it is a part of its own inside the button.
        val allowed = By.text(Pattern.compile("display over other apps is allowed", Pattern.CASE_INSENSITIVE))
        val button = find(allowed).run { if (isEnabled) parent else this }
        assertFalse("The app asks for the permission again", button.isEnabled)
        screenshot("app")
    }

    /** An update ends the app, and the override with it. The tile must not say that it is still on. */
    @Test
    fun updateDuringAnOverrideLeavesNothingBehind() {
        val chosen = brightness()
        openTiles()
        waitForTile(on = true)
        screenshot("before")
        shell("cmd statusbar collapse")
        update()
        waitForBrightness("back to $normal") { abs(it - normal) < 0.01f }
        openTiles()
        waitForTile(on = false)
        screenshot("after")
        // One tap is enough to turn it on again.
        tap(TILE_BUTTON)
        waitForBrightness("the last choice, $chosen") { abs(it - chosen) < 0.02f }
        screenshot("on-again")
    }

    /** What a screen reader says about the tile. It belongs to what is around the picture of the tile. */
    private fun waitForTile(on: Boolean) {
        val end = System.currentTimeMillis() + TIMEOUT
        var around: List<AccessibilityNodeInfo>
        do {
            instrumentation.uiAutomation.clearCache() // It can still hold the tile from before the update.
            around = instrumentation.uiAutomation.windows.mapNotNull { it.root }.firstNotNullOfOrNull { findTile(it) }
                ?.let { tile -> generateSequence(tile) { it.parent }.take(4).toList() }.orEmpty()
            val switch = around.firstOrNull { it.isCheckable }
            if (switch != null && switch.isChecked == on) return
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        val found = around.joinToString { "${it.className} ${it.stateDescription} checkable=${it.isCheckable} checked=${it.isChecked}" }
        throw AssertionError("The tile is not ${if (on) "on" else "off"}: $found")
    }

    private fun findTile(node: AccessibilityNodeInfo): AccessibilityNodeInfo? =
        if (node.contentDescription?.contains(TILE_LABEL) == true) {
            node
        } else {
            (0 until node.childCount).firstNotNullOfOrNull { index -> node.getChild(index)?.let(::findTile) }
        }

    private fun tapTile() {
        openTiles()
        tap(TILE_BUTTON)
        shell("cmd statusbar collapse")
    }

    /** Android ignores the command while the panel is still closing. */
    private fun openTiles() {
        repeat(3) {
            shell("cmd statusbar expand-settings")
            if (device.wait(Until.hasObject(TILE_BUTTON), 2 * SHORT)) {
                // The first command sometimes opens the notifications only, with a few tiles above them.
                shell("cmd statusbar expand-settings")
                return Thread.sleep(SETTLE) // Tiles take no taps while the panel opens.
            }
        }
    }

    /** A tap is lost when the panel is not ready for it, so this looks at the brightness before the next one. */
    private fun switchTo(on: Boolean) {
        for (attempt in 1..3) {
            tapTile()
            val end = System.currentTimeMillis() + SHORT
            while (System.currentTimeMillis() < end) {
                if ((abs(brightness() - normal) > 0.01f) == on) return
                Thread.sleep(POLL)
            }
        }
        throw AssertionError("The tile does not turn the override ${if (on) "on" else "off"}")
    }

    /** The bar stays for 5 seconds only, so do not wait for a moment without any change on the screen. */
    private fun swipeToDark() {
        val configurator = Configurator.getInstance()
        val before = configurator.waitForIdleTimeout
        configurator.waitForIdleTimeout = POLL
        try {
            val bar = device.wait(Until.findObject(SLIDER), SHORT)?.visibleBounds ?: return
            device.swipe(bar.centerX() + bar.width() / 4, bar.centerY(), bar.left + bar.width() / 10, bar.centerY(), 20)
            Thread.sleep(POLL)
        } catch (e: StaleObjectException) {
            // The bar left at this moment.
        } finally {
            configurator.waitForIdleTimeout = before
        }
    }

    /** What Android really uses for the screen, from 0 to 1, and not only the setting. Screenshots do not show it. */
    private fun brightness(): Float {
        val line = shell("dumpsys display").lines().firstOrNull { CURRENT_BRIGHTNESS in it }
        assertNotNull("dumpsys display has no $CURRENT_BRIGHTNESS", line)
        return line!!.substringAfter(CURRENT_BRIGHTNESS).trim().toFloat()
    }

    private fun waitForBrightness(what: String, expected: (Float) -> Boolean) {
        val end = System.currentTimeMillis() + TIMEOUT
        var now: Float
        do {
            now = brightness()
            if (expected(now)) return
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("The brightness is $now, not $what")
    }

    private companion object {
        const val TILE = "$APP/$APP.TemporaryBrightnessTileService"
        const val CURRENT_BRIGHTNESS = "mCachedBrightnessInfo.adjustedBrightness="
        const val TILE_LABEL = "Override screen brightness"
        val TILE_BUTTON: BySelector = By.pkg("com.android.systemui").descContains(TILE_LABEL)
        val SLIDER: BySelector = By.pkg(APP).clazz("android.widget.SeekBar")
    }
}
