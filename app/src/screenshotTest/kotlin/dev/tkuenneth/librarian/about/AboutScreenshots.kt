/*
 * Copyright 2026 Thomas Künneth
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.tkuenneth.librarian.about

import android.graphics.Bitmap
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.android.tools.screenshot.PreviewTest
import dev.tkuenneth.librarian.COMPACT_HEIGHT
import dev.tkuenneth.librarian.COMPACT_WIDTH
import dev.tkuenneth.librarian.EXPANDED_WIDTH
import dev.tkuenneth.librarian.LARGE_FONT
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.MEDIUM_HEIGHT

private const val BUTTON_NAVIGATION_BAR = 126
private const val LOW_HEIGHT = 250
private const val MIDWAY = 200
private const val ICON_SIZE = 192
private const val ICON_COLOR = 0xFF7A5C3E.toInt()

private val appIcon =
    Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888).apply { eraseColor(ICON_COLOR) }.asImageBitmap()

private val navigationBar = WindowInsetsCompat.Builder()
    .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, BUTTON_NAVIGATION_BAR))
    .build()

@PreviewTest
@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT, fontScale = LARGE_FONT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = COMPACT_HEIGHT)
@Composable
fun About() = AboutAt(scrollOffset = 0)

@PreviewTest
@Preview(widthDp = COMPACT_WIDTH, heightDp = LOW_HEIGHT)
@Composable
fun AboutScrolledMidway() = AboutAt(scrollOffset = MIDWAY)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutAt(scrollOffset: Int) {
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(navigationBar)) {
        LibrarianTheme {
            Surface(color = BottomSheetDefaults.ContainerColor) {
                AboutContent(
                    appIcon = appIcon,
                    version = "Version 1.2.3 (45)",
                    onShowOpenSourceLicenses = {},
                    onShowSourceCode = {},
                    scrollState = ScrollState(scrollOffset),
                )
            }
        }
    }
}
