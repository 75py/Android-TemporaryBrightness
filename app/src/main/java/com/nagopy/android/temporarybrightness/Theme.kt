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

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

internal val AppBarColor = Color(0xFF2196F3)

/** Always light, like the pictures on the screen. */
private val Colors = lightColorScheme(
    primary = Color(0xFF1976D2), // Darker than the app bar, so that small text is readable
    onPrimary = Color.White,
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF212121),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF212121),
    onSurfaceVariant = Color(0xFF616161),
    surfaceContainer = Color.White, // Menus
    surfaceContainerHigh = Color.White // Dialogs
)

/** The app bar and the steps. Smaller than usual, so that the longest Japanese step fits on one line. */
private val Texts = Typography().run {
    copy(
            titleLarge = titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
            // Japanese letters are higher than English ones, so the font decides how far apart the lines are
            bodyLarge = bodyLarge.copy(fontSize = 18.sp, lineHeight = TextUnit.Unspecified, letterSpacing = 0.sp)
    )
}

@Composable
fun TemporaryBrightnessTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Texts, content = content)
}
