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

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile.*
import android.service.quicksettings.TileService
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class TemporaryBrightnessTileService : TileService() {

    @Inject
    lateinit var overlayViewManager: OverlayViewManager

    @Inject
    lateinit var brightnessOverride: BrightnessOverride

    override fun onClick() {
        Timber.d("onClick")
        // Not the state of the tile, which Android may not have handed over yet.
        when (currentState()) {
            STATE_ACTIVE -> {
                brightnessOverride.stopOverride()
            }
            STATE_INACTIVE -> {
                if (brightnessOverride.startOverride()) {
                    // Close the Quick Settings panel
                    val intent = Intent(this, DummyActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivityAndCollapseCompat(intent)
                }
            }
        }

        updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startActivityAndCollapseCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this.applicationContext,
                    0,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        Timber.d("onTileAdded")
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        Timber.d("onTileRemoved")
    }

    override fun onStartListening() {
        super.onStartListening()
        Timber.d("onStartListening")
        updateTile()
    }

    override fun onStopListening() {
        super.onStopListening()
        Timber.d("onStopListening")
    }

    private fun currentState(): Int = when {
        !overlayViewManager.overlayPermission().isGranted(this) -> STATE_UNAVAILABLE
        brightnessOverride.isEnabled() -> STATE_ACTIVE
        else -> STATE_INACTIVE
    }

    private fun updateTile() {
        // Android can call this service before it hands over the tile, so this can be null.
        val tile = qsTile ?: return
        tile.state = currentState()
        tile.updateTile()
    }
}
