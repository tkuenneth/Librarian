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

import android.content.Context
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tkuenneth.librarian.COMPACT_MARGIN
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.MEDIUM_MARGIN
import dev.tkuenneth.librarian.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AboutSheetsCutoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val licenseNote = ApplicationProvider.getApplicationContext<Context>().getString(R.string.license_note)

    @Test
    @Config(qualifiers = WIDER_THAN_THE_SHEET)
    fun about_besideTheCamera_hasTheSameMarginAtBothSides() {
        showBesideTheCamera(licenseNote) { AboutBottomSheet(onDismissRequest = {}) }

        val besideTheSheet = (WIDE_WINDOW_WIDTH - CAMERA - BottomSheetDefaults.SheetMaxWidth) / 2
        val expected = besideTheSheet + MEDIUM_MARGIN
        assertEquals(expected to expected, spaceBesideTheContent(WIDE_WINDOW_WIDTH))
    }

    @Test
    @Config(qualifiers = WIDER_THAN_THE_SHEET)
    fun licences_besideTheCamera_haveTheSameMarginAtBothSides() {
        showBesideTheCamera(A_LIBRARY_THE_APP_SHIPS) { OpenSourceLicensesBottomSheet(onDismissRequest = {}) }

        val besideTheSheet = (WIDE_WINDOW_WIDTH - CAMERA - BottomSheetDefaults.SheetMaxWidth) / 2
        val expected = besideTheSheet + MEDIUM_MARGIN
        assertEquals(expected to expected, spaceBesideTheContent(WIDE_WINDOW_WIDTH))
    }

    @Test
    @Config(qualifiers = NARROWER_THAN_THE_SHEET)
    fun about_inAWindowItFills_startsWhereTheCameraEnds() {
        showBesideTheCamera(licenseNote) { AboutBottomSheet(onDismissRequest = {}) }

        assertEquals(COMPACT_MARGIN to COMPACT_MARGIN, spaceBesideTheContent(NARROW_WINDOW_WIDTH))
    }

    @Test
    @Config(qualifiers = NARROWER_THAN_THE_SHEET)
    fun licences_inAWindowTheyFill_startWhereTheCameraEnds() {
        showBesideTheCamera(A_LIBRARY_THE_APP_SHIPS) { OpenSourceLicensesBottomSheet(onDismissRequest = {}) }

        assertEquals(COMPACT_MARGIN to COMPACT_MARGIN, spaceBesideTheContent(NARROW_WINDOW_WIDTH))
    }

    private fun spaceBesideTheContent(windowWidth: Dp): Pair<Dp, Dp> {
        val content = composeTestRule.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        return content.left - CAMERA to windowWidth - content.right
    }

    private fun showBesideTheCamera(oneOfItsEntries: String, sheet: @Composable () -> Unit) {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(CAMERA.value.toInt(), 0, 0, 0))
            .build()
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                LibrarianTheme { sheet() }
            }
        }
        composeTestRule.waitUntilExactlyOneExists(hasScrollAction() and hasAnyDescendant(hasText(oneOfItsEntries)), CONTENT_TIMEOUT_MILLIS)
        composeTestRule.waitForIdle()
    }

    private companion object {
        const val WIDER_THAN_THE_SHEET = "w900dp-h400dp-mdpi"
        const val NARROWER_THAN_THE_SHEET = "w500dp-h800dp-mdpi"
        const val A_LIBRARY_THE_APP_SHIPS = "AboutLibraries Core Library"
        const val CONTENT_TIMEOUT_MILLIS = 10_000L
        val NARROW_WINDOW_WIDTH = 500.dp
        val WIDE_WINDOW_WIDTH = 900.dp
        val CAMERA = 60.dp
    }
}
