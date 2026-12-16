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

package dev.tkuenneth.librarian.library

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE
import dev.tkuenneth.librarian.testsupport.DENSE_SCREEN
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import dev.tkuenneth.librarian.testsupport.PHONE_ON_ITS_SIDE_WINDOW
import dev.tkuenneth.librarian.testsupport.TALL_COMPACT_WINDOW
import dev.tkuenneth.librarian.testsupport.TALL_EXPANDED_WINDOW
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = TALL_COMPACT_WINDOW)
class CoverDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val stored = StoredRecord(1, NIGHT_FERRY)
    private val cover = composeTestRule.onNodeWithContentDescription(NIGHT_FERRY.album)
    private val scrim = composeTestRule.onNodeWithContentDescription(
        ApplicationProvider.getApplicationContext<Context>().getString(R.string.close_cover)
    )
    private var shown by mutableStateOf<StoredRecord?>(stored)

    private fun show() {
        composeTestRule.setContent { LibrarianTheme { CoverDialog(shown, onDismiss = { shown = null }) } }
    }

    private fun assertCentred(side: Float) {
        show()
        val window = scrim.getBoundsInRoot()
        val bounds = cover.getBoundsInRoot()
        assertEquals(side, bounds.width.value, ROUNDING)
        assertEquals(side, bounds.height.value, ROUNDING)
        assertEquals((window.left + window.right).value, (bounds.left + bounds.right).value, ROUNDING)
        assertEquals((window.top + window.bottom).value, (bounds.top + bounds.bottom).value, ROUNDING)
    }

    private val savedSide get() = with(composeTestRule.density) { THUMBNAIL_SIDE.toDp().value }

    private val windowSize get() = ApplicationProvider.getApplicationContext<Context>().resources.configuration

    @Test
    @Config(qualifiers = TALL_EXPANDED_WINDOW)
    fun whereItFits_theCoverHasTheSizeItWasSavedWith() = assertCentred(savedSide)

    @Test
    @Config(qualifiers = TALL_EXPANDED_WINDOW + DENSE_SCREEN)
    fun onADenseScreen_theCoverIsNotDrawnLargerThanSaved() = assertCentred(savedSide)

    @Test
    fun inANarrowWindow_theCoverShrinksToItsWidth() = assertCentred(windowSize.screenWidthDp.toFloat())

    @Test
    @Config(qualifiers = PHONE_ON_ITS_SIDE_WINDOW)
    fun inALowWindow_theCoverShrinksToItsHeight() = assertCentred(windowSize.screenHeightDp.toFloat())

    @Test
    fun aTapOnTheCover_closesIt() {
        show()
        cover.assertIsDisplayed()
        cover.performTouchInput { click() }
        cover.assertDoesNotExist()
    }

    @Test
    fun aTapBesideTheCover_closesIt() {
        show()
        scrim.performTouchInput { click(Offset(1f, 1f)) }
        cover.assertDoesNotExist()
    }

    @Test
    fun theCover_staysWhileItFadesOut() {
        show()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread { shown = null }
        repeat(FRAMES_INTO_THE_FADE) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }
        cover.assertExists()
        composeTestRule.mainClock.autoAdvance = true
        cover.assertDoesNotExist()
    }

    private companion object {
        const val ROUNDING = 1f
        const val FRAMES_INTO_THE_FADE = 5
    }
}
