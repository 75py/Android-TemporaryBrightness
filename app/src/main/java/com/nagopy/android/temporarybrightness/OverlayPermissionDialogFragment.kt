package com.nagopy.android.temporarybrightness

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.nagopy.android.overlayviewmanager.OverlayPermission
import timber.log.Timber

/** Explains why the overlay permission is needed and opens its settings screen. */
class OverlayPermissionDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.app_name)
            .setMessage(getString(R.string.overlay_permission_rationale, getString(R.string.app_name)))
            .setPositiveButton(R.string.grant_overlay_permission) { _, _ ->
                requireActivity().openOverlayPermissionSettings()
            }
            .create()

    companion object {
        private const val TAG = "OverlayPermissionDialog"

        fun show(fragmentManager: FragmentManager) {
            // The fragment manager restores the dialog when the activity is recreated
            if (fragmentManager.findFragmentByTag(TAG) == null) {
                OverlayPermissionDialogFragment().show(fragmentManager, TAG)
            }
        }
    }
}

fun Activity.openOverlayPermissionSettings() {
    try {
        startActivity(OverlayPermission().settingsIntent(this))
    } catch (e: ActivityNotFoundException) {
        Timber.w(e, "The overlay permission settings are unavailable")
    }
}
