/*
 * Copyright 2018 75py
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.nagopy.android.temporarybrightness

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.oss.licenses.v2.OssLicensesMenuActivity
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var overlayViewManager: OverlayViewManager

    @Inject
    lateinit var handler: Handler

    private var canDrawOverlays by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        // White icons on the blue app bar, which reaches behind the status bar
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        )
        super.onCreate(savedInstanceState)

        canDrawOverlays = canDrawOverlays()
        setContent {
            TemporaryBrightnessTheme {
                MainScreen(
                    canDrawOverlays = canDrawOverlays,
                    onRequestPermission = ::openOverlayPermissionSettings,
                    onOpenPrivacyPolicy = { openUrl(getString(R.string.privacy_policy_url)) },
                    onOpenLicenses = { startActivity(Intent(this, OssLicensesMenuActivity::class.java)) },
                    onOpenSourceCode = { openUrl("https://github.com/75py/Android-TemporaryBrightness") }
                )
            }
        }

        if (savedInstanceState == null) {
            requestAgeSignal(this)
        }
    }

    override fun onRestart() {
        super.onRestart()
        handler.postDelayed({
            canDrawOverlays = canDrawOverlays()
        }, 500)
    }

    private fun canDrawOverlays() = overlayViewManager.overlayPermission().isGranted(this)

    private fun openOverlayPermissionSettings() {
        try {
            startActivity(overlayViewManager.overlayPermission().settingsIntent(this))
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "The overlay permission settings are unavailable")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "No browser is available")
        }
    }

}
