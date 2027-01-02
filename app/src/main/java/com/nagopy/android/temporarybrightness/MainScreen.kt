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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun MainScreen(
    canDrawOverlays: Boolean,
    onRequestPermission: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenSourceCode: () -> Unit
) {
    Scaffold(
        topBar = { MainAppBar(onOpenPrivacyPolicy, onOpenLicenses, onOpenSourceCode) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { barPadding ->
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(barPadding)
                .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
        ) {
            HowToSetUp(canDrawOverlays, onRequestPermission)
            HowToUse()
        }
    }

    var isDialogOpen by remember { mutableStateOf(!canDrawOverlays) }
    if (isDialogOpen) {
        OverlayPermissionDialog(
            onGrant = {
                isDialogOpen = false
                onRequestPermission()
            },
            onDismiss = { isDialogOpen = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppBar(onOpenPrivacyPolicy: () -> Unit, onOpenLicenses: () -> Unit, onOpenSourceCode: () -> Unit) {
    TopAppBar(
        title = {
            // The height of the app bar is fixed. With large text, the name would not fit into it.
            val size = with(LocalDensity.current) { 20.dp.toSp() }
            Text(stringResource(R.string.app_name), fontSize = size, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        actions = {
            Box {
                var isMenuOpen by remember { mutableStateOf(false) }
                IconButton(onClick = { isMenuOpen = true }) {
                    Icon(painterResource(R.drawable.ic_action_more), stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    for ((label, open) in listOf(
                        R.string.privacy_policy to onOpenPrivacyPolicy,
                        R.string.open_source_license to onOpenLicenses,
                        R.string.source_code to onOpenSourceCode
                    )) {
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            onClick = {
                                isMenuOpen = false
                                open()
                            }
                        )
                    }
                }
            }
        },
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = AppBarColor,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

@Composable
private fun ColumnScope.HowToSetUp(canDrawOverlays: Boolean, onRequestPermission: () -> Unit) {
    Heading(R.string.h_how_to_set_up)
    Description(R.string.p_how_to_set_up)

    Step(R.string.h_allow_permission)
    Description(R.string.p_allow_permission)
    Button(
        onClick = onRequestPermission,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        enabled = !canDrawOverlays
    ) {
        Text(
            stringResource(
                if (canDrawOverlays) R.string.overlay_permission_is_allowed else R.string.request_overlay_permission
            )
        )
    }

    Step(R.string.h_edit_qs)
    Description(R.string.p_edit_qs)
    Picture(R.drawable.qs_edit)

    Step(R.string.h_drag_and_drop)
    Description(R.string.p_drag_and_drop)
    Picture(R.drawable.qs_drag)
}

@Composable
private fun ColumnScope.HowToUse() {
    Heading(R.string.h_how_to_use, Modifier.padding(top = 16.dp))

    Step(R.string.h_expand_qs)

    Step(R.string.h_tap_qs_icon)
    Picture(R.drawable.qt_tap_icon)
    Description(R.string.p_tap_qs_icon)
    Picture(R.drawable.qt_tap_icon2)
    Description(R.string.p_tap_qs_icon2)
}

@Composable
private fun Heading(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(stringResource(text), modifier, style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun Step(@StringRes text: Int) {
    Text(stringResource(text), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun Description(@StringRes text: Int) {
    Text(
        stringResource(text),
        Modifier.padding(start = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyLarge
    )
}

@Composable
private fun ColumnScope.Picture(@DrawableRes picture: Int) {
    Image(
        painterResource(picture),
        contentDescription = null,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .widthIn(max = LocalWindowInfo.current.containerDpSize.width * 2 / 3)
    )
}

@Composable
private fun OverlayPermissionDialog(onGrant: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_name)) },
        text = { Text(stringResource(R.string.overlay_permission_rationale, stringResource(R.string.app_name))) },
        confirmButton = {
            TextButton(onClick = onGrant) { Text(stringResource(R.string.grant_overlay_permission)) }
        }
    )
}

@Preview
@Composable
private fun MainScreenPreview() {
    TemporaryBrightnessTheme {
        MainScreen(canDrawOverlays = true, {}, {}, {}, {})
    }
}
