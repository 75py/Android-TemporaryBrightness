package com.nagopy.android.temporarybrightness.acceptance

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.os.PowerManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.net.Socket
import java.util.regex.Pattern
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

/** One test per thing a person can do with the app. Every step leaves a screenshot. */
@RunWith(AndroidJUnit4::class)
class AcceptanceTest {
    @get:Rule
    val testName = TestName()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private var shots = 0

    /** On a failure, keep what was on the screen and what the app logged. */
    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) {
            // Without a screenshot, the rest still says what went wrong.
            runCatching { screenshot("failed") }
            device.dumpWindowHierarchy(output("screen.xml"))
            output("log.txt").writeText(
                device.executeShellCommand("logcat -d -s AgeSignal ActivityManager ActivityTaskManager AndroidRuntime"),
            )
        }
    }

    /** A fresh install: no permission, no saved brightness and no tile. */
    @Before
    fun startFresh() {
        fold()
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        device.executeShellCommand("logcat -c")
        device.executeShellCommand("pm clear $APP")
        device.executeShellCommand("am force-stop $APP")
        device.executeShellCommand("appops set $APP SYSTEM_ALERT_WINDOW default")
        goHome()
        // One second after clearing, Android kills what is left of the app, even if it was opened again.
        Thread.sleep(2_000)
    }

    @After
    fun cleanUp() {
        setLanguage("en-US")
        fold()
        device.executeShellCommand("cmd statusbar collapse")
        device.executeShellCommand("cmd statusbar remove-tile $TILE")
        device.executeShellCommand("cmd locale set-app-locales $APP --user 0")
        device.setOrientationNatural()
        device.unfreezeRotation()
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
    }

    @OldestAndroid
    @Test
    fun firstLaunchLeadsToTheOverlayPermission() {
        openApp()
        find(By.text("Temporary Brightness needs \"display over other apps\" permission."))
        screenshot("dialog")
        tap(By.text("Grant permission"))
        // Android 7 opens the page of the app and not the list of apps.
        if (Build.VERSION.SDK_INT >= 26) scrollTo(SETTINGS, "Tmp Brightness").click()
        tap(By.pkg(SETTINGS).text(if (Build.VERSION.SDK_INT >= 26) "Allow display over other apps" else "Permit drawing over other apps"))
        screenshot("settings")
        // From the settings of the app to the list of apps, and then to the app.
        repeat(2) {
            if (!device.hasObject(By.pkg(APP))) device.pressBack()
            device.waitForIdle()
        }
        val allowed = By.text("Display over other apps is allowed")
        find(allowed)
        assertTrue("The button is still enabled", device.hasObject(By.pkg(APP).enabled(false).hasDescendant(allowed)))
        screenshot("allowed")
    }

    @OldestAndroid
    @Test
    fun tileOverridesTheBrightnessUntilItIsTappedAgain() {
        val normal = brightness()
        startWithTile(screenshotOfTiles = true)
        waitForBrightness("192 of 255, the first value") { abs(it - 192 / 255f) < 0.02f }
        screenshotOfBar("started")

        dragTo(0.1f)
        waitForBrightness("dark") { it < 0.2f }
        assertTrue("The bar is still there", device.wait(Until.gone(SLIDER), TIMEOUT))
        val chosen = brightness()
        assertTrue("The brightness did not stay without the bar: $chosen", chosen < 0.2f)
        screenshot("bar-hidden")

        tapTile()
        waitForBrightness("back to $normal") { abs(it - normal) < 0.01f }
        screenshot("stopped")
        tapTile()
        waitForBrightness("the last choice, $chosen") { abs(it - chosen) < 0.02f }
    }

    /** The other tests bring the bar back when it is gone too early, so only this one notices that. */
    @Test
    fun barWaitsForATouchAndThenHides() {
        startWithTile(hasToSeeTheBar = true)
        // The bar stays for 5 seconds. A busy machine can take some of them to find it.
        val seen = System.currentTimeMillis()
        assertTrue("The bar is still there", withoutWaitingForIdle { device.wait(Until.gone(SLIDER), TIMEOUT) })
        val stayed = System.currentTimeMillis() - seen
        assertTrue("The bar was there for $stayed ms only", stayed > 2_000)
        waitForBrightness("192 of 255, the first value") { abs(it - 192 / 255f) < 0.02f }
        screenshot("bar-hidden")
    }

    @OldestAndroid
    @Test
    fun turningTheScreenOffEndsTheOverride() {
        val normal = brightness()
        startWithTile()
        waitForBrightness("192 of 255, the first value") { abs(it - 192 / 255f) < 0.02f }
        // Without this, the whole device goes to sleep with the screen. The emulator of Android 7.0 does not
        // survive that: afterwards it often stops answering adb, and the tests wait forever.
        val awake = instrumentation.context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "acceptance:screen-off")
        awake.acquire(TIMEOUT)
        try {
            device.sleep()
            Thread.sleep(SHORT)
            device.wakeUp()
        } finally {
            awake.release()
        }
        device.executeShellCommand("wm dismiss-keyguard")
        waitForBrightness("back to $normal") { abs(it - normal) < 0.01f }
        assertTrue("The bar is still there", device.wait(Until.gone(SLIDER), TIMEOUT))
        screenshot("screen-on-again")
    }

    @Test
    fun otherAppsCanBeUsedWhileTheBrightnessIsOverridden() {
        val bar = startWithTile().visibleBounds
        dragTo(0.9f)
        waitForBrightness("bright") { it > 0.8f }
        val chosen = brightness()
        assertTrue("The bar is still there", device.wait(Until.gone(SLIDER), TIMEOUT))
        catchLinks()
        instrumentation.context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_CODE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        assertOpensAddress(SOURCE_CODE)
        // The invisible bar must not take the touches of the app behind it.
        repeat(3) {
            // One tap can get lost while the other app is still opening.
            if (!device.hasObject(By.text(LinkActivity.TAPPED))) device.click(bar.centerX(), bar.centerY())
            device.wait(Until.hasObject(By.text(LinkActivity.TAPPED)), SHORT)
        }
        assertOpensAddress(LinkActivity.TAPPED)
        waitForBrightness("the choice, $chosen") { abs(it - chosen) < 0.02f }
        screenshot("other-app")
        device.setOrientationLandscape()
        waitForBrightness("the choice after a rotation, $chosen") { abs(it - chosen) < 0.02f }
        screenshot("landscape")
    }

    @Test
    fun tileDoesNothingWithoutThePermission() {
        val normal = brightness()
        device.executeShellCommand("cmd statusbar add-tile $TILE")
        tapTile()
        assertFalse("The bar is there", device.wait(Until.hasObject(SLIDER), SHORT))
        waitForBrightness("unchanged, $normal") { abs(it - normal) < 0.01f }
        // Android shows a tile that cannot be used in a darker color. Its button says nothing about it on Android 17.
        openTiles()
        val unusable = tileBrightness()
        screenshot("tile")
        device.executeShellCommand("cmd statusbar collapse")
        allowOverlay()
        openTiles()
        val usable = tileBrightness()
        assertTrue("The tile looks usable: $unusable, and $usable with the permission", usable - unusable > 30)
    }

    @Test
    fun japaneseIsShown() {
        device.executeShellCommand("cmd locale set-app-locales $APP --user 0 --locales ja-JP")
        openApp()
        find(By.text("Temporary Brightnessは「他のアプリの上に重ねて表示」の許可が必要です。"))
        screenshot("dialog")
        allowOverlay()
        openApp()
        find(By.text("設定方法"))
        screenshot("top")
        scrollToTheEnd(By.textStartsWith("クイック設定パネルのアイコンをもう一度タップ"))
        screenshot("end")
        tap(By.pkg(APP).desc("その他のオプション"))
        for (item in listOf("プライバシーポリシー", "オープンソースライセンス", "ソースコード")) find(By.text(item))
        screenshot("menu")
    }

    @OldestAndroid
    @Test
    fun instructionsCanBeReadToTheEnd() {
        allowOverlay()
        openApp()
        find(By.text("How to set up"))
        screenshot("top")
        scrollToTheEnd(By.textStartsWith("When you tap the Quick Settings icon again"))
        screenshot("end")
    }

    /** Turned on its side, a folded phone is so wide that there is room for more in the title bar. */
    @OldestAndroid
    @Test
    fun appCanBeReadInLandscape() {
        allowOverlay()
        openApp()
        device.setOrientationLandscape()
        waitForLandscape()
        find(By.text("How to set up"))
        assertFalse("The menu button has words beside its icon", device.wait(Until.hasObject(By.pkg(APP).text(MENU_WORDS)), SHORT))
        find(By.pkg(APP).desc("More"))
        screenshot("top")
        scrollToTheEnd(By.textStartsWith("When you tap the Quick Settings icon again"))
        screenshot("end")
    }

    @Test
    fun linksAndLicensesOpen() {
        allowOverlay()
        openApp()
        openMenu("Open source license")
        find(By.textContains("Activity"))
        screenshot("licenses")
        device.pressBack()
        catchLinks()
        for ((link, address) in listOf("Privacy policy" to PRIVACY_POLICY, "Source code" to SOURCE_CODE)) {
            openMenu(link)
            assertOpensAddress(address)
            screenshot(link.replace(' ', '-'))
            device.pressBack()
        }
    }

    @Test
    fun overrideStaysWhenTheDeviceChanges() {
        val normal = brightness()
        startWithTile()
        dragTo(0.9f)
        waitForBrightness("bright") { it > 0.8f }
        val chosen = brightness()
        assertTrue("The bar is still there", device.wait(Until.gone(SLIDER), TIMEOUT))
        setLanguage("ja-JP")
        waitForBrightness("the choice in Japanese, $chosen") { abs(it - chosen) < 0.02f }
        openTiles(JAPANESE_TILE)
        find(JAPANESE_TILE)
        screenshot("japanese-tile")
        device.executeShellCommand("cmd statusbar collapse")
        unfold()
        waitForBrightness("the choice on the inner display, $chosen") { abs(it - chosen) < 0.02f }
        screenshot("unfolded")
        openTiles(JAPANESE_TILE)
        tap(JAPANESE_TILE)
        device.executeShellCommand("cmd statusbar collapse")
        waitForBrightness("back to $normal") { abs(it - normal) < 0.01f }
        openApp()
        find(By.text("設定方法"))
        assertFalse("The menu button has words beside its icon", device.wait(Until.hasObject(By.pkg(APP).text(MENU_WORDS)), SHORT))
        find(By.pkg(APP).desc("その他のオプション"))
        screenshot("app-unfolded")
    }

    /** The home key works a little later and could then close the app that a test has just opened. */
    private fun goHome() {
        device.executeShellCommand("cmd statusbar collapse")
        device.executeShellCommand("am start -W -a android.intent.action.MAIN -c android.intent.category.HOME")
    }

    private fun startWithTile(screenshotOfTiles: Boolean = false, hasToSeeTheBar: Boolean = false): UiObject2 {
        allowOverlay()
        device.executeShellCommand("cmd statusbar add-tile $TILE")
        openTiles()
        find(TILE_BUTTON)
        if (screenshotOfTiles) screenshot("tiles")
        val normal = brightness()
        tap(TILE_BUTTON)
        // The panel closes by itself, and the bar appears.
        if (hasToSeeTheBar) return findSlider()
        withoutWaitingForIdle { device.wait(Until.findObject(SLIDER), 2 * SHORT) }?.let { return it }
        // On a busy machine, the bar can hide itself before the panel has closed. Then bring it back, but only when
        // the tap did start the override. The page with the results says so.
        waitForBrightness("another than $normal, so the tap did nothing") { abs(it - normal) > 0.01f }
        output("retries.txt").appendText("The tile was on, but the bar was not there, and was brought back\n")
        return bringBarBack()
    }

    /**
     * The bar stays for 5 seconds only. On a busy machine, the test otherwise waits up to 10 seconds for a
     * moment without any change on the screen before it looks at all.
     */
    private fun findSlider(): UiObject2 = withoutWaitingForIdle { find(SLIDER) }

    private fun <T> withoutWaitingForIdle(action: () -> T): T {
        val configurator = Configurator.getInstance()
        val before = configurator.waitForIdleTimeout
        configurator.waitForIdleTimeout = POLL
        try {
            return action()
        } finally {
            configurator.waitForIdleTimeout = before
        }
    }

    /** How bright the tile is drawn on average, from 0 to 255. */
    private fun tileBrightness(): Int {
        val tile = find(TILE_BUTTON).visibleBounds
        val screen = instrumentation.uiAutomation.takeScreenshot()!!.copy(Bitmap.Config.ARGB_8888, false)
        val pixels = IntArray(tile.width() * tile.height())
        screen.getPixels(pixels, 0, tile.width(), tile.left, tile.top, tile.width(), tile.height())
        return pixels.map { (Color.red(it) + Color.green(it) + Color.blue(it)) / 3 }.average().toInt()
    }

    private fun tapTile() {
        openTiles()
        tap(TILE_BUTTON)
        device.executeShellCommand("cmd statusbar collapse")
    }

    /** Brings the bar back when it has hidden itself: it stays for 5 seconds only. */
    private fun bringBarBack(): UiObject2 = withoutWaitingForIdle { device.findObject(SLIDER) } ?: run {
        tapTile()
        tapTile()
        findSlider()
    }

    /** Takes the picture again if the bar hid itself before it was taken, as on a busy machine. */
    private fun screenshotOfBar(step: String) {
        repeat(3) {
            bringBarBack()
            screenshot(step, quick = true)
            if (device.hasObject(SLIDER)) return
            shots--
        }
        fail("The picture was taken too late to show the bar")
    }

    private fun dragTo(position: Float) {
        // Looks only once. Between two looks, the bar can hide itself.
        val bar = bringBarBack()
        val bounds = withoutWaitingForIdle { bar.visibleBounds }
        device.swipe(
            bounds.centerX() + bounds.width() / 4,
            bounds.centerY(),
            bounds.left + (bounds.width() * position).toInt(),
            bounds.centerY(),
            20,
        )
    }

    /**
     * What Android really uses for the screen, from 0 to 1, and not only the setting. Screenshots do
     * not show it.
     */
    private fun brightness(): Float {
        if (Build.VERSION.SDK_INT < 31) {
            val override = device.executeShellCommand("dumpsys power").substringAfter("mScreenBrightnessOverrideFromWindowManager=").lines()[0]
            val now = override.toFloat().takeIf { it >= 0 } ?: device.executeShellCommand("settings get system screen_brightness").trim().toFloat()
            return now / 255
        }
        val line = device.executeShellCommand("dumpsys display").lines().firstOrNull { CURRENT_BRIGHTNESS in it }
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
        output("brightness.txt").writeText(
            device.executeShellCommand("dumpsys display").lines().filter { "rightness" in it }.joinToString("\n"),
        )
        throw AssertionError("The brightness is $now, not $what")
    }

    private fun openApp() {
        val intent = instrumentation.context.packageManager.getLaunchIntentForPackage(APP)
        assertNotNull("$APP has no launcher icon", intent)
        instrumentation.context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
        // Right after the emulator started, this can take longer than anything else.
        find(By.pkg(APP).text("Temporary Brightness"), 3 * TIMEOUT)
    }

    private fun waitForLandscape() {
        val end = System.currentTimeMillis() + TIMEOUT
        while (System.currentTimeMillis() < end) {
            try {
                if (find(By.pkg(APP).depth(0)).visibleBounds.run { width() > height() }) return
            } catch (_: StaleObjectException) {
                // The app is being drawn again for the new orientation.
            }
            Thread.sleep(POLL)
        }
        throw AssertionError("The app did not turn to landscape")
    }

    private fun allowOverlay() = device.executeShellCommand("appops set $APP SYSTEM_ALERT_WINDOW allow")

    private fun openMenu(item: String) {
        tap(By.pkg(APP).desc("More"))
        tap(By.text(item))
    }

    /** Really to the end, so that every run takes the same picture. */
    private fun scrollToTheEnd(last: BySelector) {
        // Not the size of the display: turned on its side, a foldable phone can still report the upright one.
        val page = find(By.pkg(APP).scrollable(true)).visibleBounds
        fun swipeUp() {
            device.swipe(page.centerX(), page.top + page.height() * 4 / 5, page.centerX(), page.top + page.height() / 5, 10)
            device.waitForIdle()
        }
        // On a busy machine, a swipe can move the page only a little. In landscape, the page is many screens long.
        for (swipe in 1..30) {
            if (device.hasObject(last)) break
            swipeUp()
        }
        find(last)
        repeat(2) { swipeUp() }
    }

    private fun scrollTo(pkg: String, text: String): UiObject2 {
        if (!device.wait(Until.hasObject(By.pkg(pkg).text(text)), SHORT)) {
            // Nothing scrolls when everything fits on the screen.
            device.wait(Until.findObject(By.pkg(pkg).scrollable(true)), SHORT)
                ?.scrollUntil(Direction.DOWN, Until.hasObject(By.pkg(pkg).text(text)))
        }
        return find(By.pkg(pkg).text(text))
    }

    /** Android ignores the command while the panel is still closing. */
    private fun openTiles(tile: BySelector = TILE_BUTTON) {
        repeat(3) {
            device.executeShellCommand("cmd statusbar expand-settings")
            if (device.wait(Until.hasObject(tile), 2 * SHORT)) {
                // The first command sometimes opens the notifications only, with a few tiles above them.
                device.executeShellCommand("cmd statusbar expand-settings")
                return Thread.sleep(SETTLE) // Tiles take no taps while the panel opens.
            }
        }
    }

    /** Makes [LinkActivity] the browser. Call it before tapping a link. */
    private fun catchLinks() = device.executeShellCommand(
        "cmd role add-role-holder android.app.role.BROWSER ${instrumentation.context.packageName}",
    )

    private fun assertOpensAddress(address: String) {
        find(By.pkg(instrumentation.context.packageName).text(address))
    }

    /** Finds it again when the screen was redrawn between finding and tapping. */
    private fun tap(selector: BySelector) {
        repeat(3) {
            try {
                return find(selector).click()
            } catch (_: StaleObjectException) {
                device.waitForIdle()
            }
        }
        find(selector).click()
    }

    /** Closes the device with its hinge, so Android switches to the cover display. */
    private fun fold() = moveHinge("fold") { it < INNER_WIDTH_DP }

    private fun unfold() = moveHinge("unfold") { it >= INNER_WIDTH_DP }

    private fun moveHinge(command: String, expected: (Int) -> Boolean) {
        if (Build.VERSION.SDK_INT < 36) return // The emulator with the oldest Android is no foldable.
        val answer = Socket("10.0.2.2", CONSOLE_PORT).use { console ->
            console.soTimeout = TIMEOUT.toInt()
            val token = device.executeShellCommand("cat /data/local/tmp/console-token").trim()
            console.outputStream.write("auth $token\n$command\nquit\n".toByteArray())
            console.inputStream.bufferedReader().readText()
        }
        assertFalse("The emulator did not $command: $answer", "KO" in answer)
        val end = System.currentTimeMillis() + TIMEOUT
        while (!expected(device.displaySizeDp.run { minOf(x, y) })) {
            assertTrue(
                "The display did not change after $command: ${device.displaySizeDp}, " +
                    device.executeShellCommand("cmd device_state state"),
                System.currentTimeMillis() < end,
            )
            Thread.sleep(POLL)
        }
        // Closing can turn the screen off.
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        device.waitForIdle()
    }

    /** Changes the language of the whole device, like a person does in the settings. */
    private fun setLanguage(tag: String) {
        if (instrumentation.context.resources.configuration.locales.toLanguageTags() == tag) return
        val automation = instrumentation.uiAutomation
        device.executeShellCommand("appops set ${instrumentation.context.packageName} WRITE_SETTINGS allow")
        automation.adoptShellPermissionIdentity("android.permission.CHANGE_CONFIGURATION", "android.permission.WRITE_SETTINGS")
        try {
            Class.forName("com.android.internal.app.LocalePicker")
                .getMethod("updateLocales", LocaleList::class.java)
                .invoke(null, LocaleList.forLanguageTags(tag))
        } finally {
            automation.dropShellPermissionIdentity()
        }
        device.waitForIdle()
    }

    /**
     * On a busy machine, Android can ask whether to close the home app, and this covers every other screen.
     * Only for the home app: when the tested app does not respond, the test must fail.
     */
    private fun letTheHomeAppContinue() {
        if (!device.hasObject(By.text("Pixel Launcher isn't responding"))) return
        device.findObject(By.text("Wait"))?.click()
        device.waitForIdle()
    }

    private fun find(selector: BySelector, timeout: Long = TIMEOUT): UiObject2 {
        val end = System.currentTimeMillis() + timeout
        var found: UiObject2?
        do {
            letTheHomeAppContinue() // Android can ask at any moment.
            found = device.wait(Until.findObject(selector), SHORT)
        } while (found == null && System.currentTimeMillis() < end)
        assertNotNull("Not on the screen: $selector", found)
        return found!!
    }

    /** [quick] is for the bar, which stays for 5 seconds only. */
    private fun screenshot(step: String, quick: Boolean = false) {
        if (!quick) {
            // The same status bar each time, so that the screenshots of two runs can be compared.
            for (demo in STATUS_BAR) device.executeShellCommand("am broadcast -a com.android.systemui.demo -e command $demo")
            device.waitForIdle()
            Thread.sleep(SETTLE) // Rotation, switches and tiles are drawn a little later.
        }
        val file = output("%02d-%s.png".format(++shots, step))
        assertTrue("No screenshot: $step", device.takeScreenshot(file, 0.5f, 90) && file.length() > 0)
    }

    /** Gradle copies this directory to acceptance/build/outputs. */
    private fun output(name: String): File {
        val dir = File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")!!)
        dir.mkdirs()
        return File(dir, "${testName.methodName}-$name")
    }

    private companion object {
        const val PRIVACY_POLICY = "https://www.nagopy.com/privacy-policy/"
        const val APP = "com.nagopy.android.temporarybrightness"
        const val SETTINGS = "com.android.settings"
        const val SOURCE_CODE = "https://github.com/75py/Android-TemporaryBrightness"
        const val TILE = "$APP/$APP.TemporaryBrightnessTileService"
        const val CURRENT_BRIGHTNESS = "mCachedBrightnessInfo.adjustedBrightness="
        val TILE_BUTTON: BySelector = By.pkg("com.android.systemui").descContains("Override screen brightness")
        val JAPANESE_TILE: BySelector = By.pkg("com.android.systemui").descContains("輝度を一時的に上書きする")
        val SLIDER: BySelector = By.pkg(APP).clazz("android.widget.SeekBar")
        val MENU_WORDS: Pattern = Pattern.compile("more|その他のオプション", Pattern.CASE_INSENSITIVE)
        const val SETTLE = 1_500L
        const val SHORT = 3_000L
        const val TIMEOUT = 20_000L
        const val INNER_WIDTH_DP = 600
        const val CONSOLE_PORT = 5554
        val STATUS_BAR = listOf(
            "enter",
            "clock -e hhmm 1200",
            "network -e wifi show -e level 4 -e fully true -e mobile hide",
            "battery -e level 100 -e plugged false",
            "notifications -e visible false",
        )
        const val POLL = 500L
    }
}

/** The test also runs on Android 7.0, the oldest one that the app supports. The others run on Android 17 only. */
annotation class OldestAndroid
