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

package dev.tkuenneth.librarian.scan

import android.Manifest
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import dev.tkuenneth.librarian.MainActivity
import dev.tkuenneth.librarian.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ScanOnDeviceTest {

    @get:Rule(order = 0)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tappingThePreview_marksTheTappedSpot() {
        val viewfinder = hasTestTag(VIEWFINDER_TAG)
        composeTestRule.waitUntilExactlyOneExists(viewfinder, TIMEOUT)
        val bounds = composeTestRule.onNode(viewfinder).fetchSemanticsNode().boundsInRoot
        val tapped = Offset(bounds.width / 4, bounds.height / 3)

        composeTestRule.onNode(viewfinder).performTouchInput { click(tapped) }

        val ring = hasTestTag(FOCUS_TAG)
        composeTestRule.waitUntilExactlyOneExists(ring, TIMEOUT)
        val center = composeTestRule.onNode(ring).fetchSemanticsNode().boundsInRoot.center
        assertEquals(bounds.left + tapped.x, center.x, PIXEL)
        assertEquals(bounds.top + tapped.y, center.y, PIXEL)

        leaveScan()
    }

    @Test
    fun onceThePreviewShows_theAppIsReportedAsFullyDrawn() {
        composeTestRule.waitUntilExactlyOneExists(hasTestTag(VIEWFINDER_TAG), TIMEOUT)
        composeTestRule.waitUntil(TIMEOUT) { composeTestRule.activity.fullyDrawnReporter.isFullyDrawnReported }

        leaveScan()
    }

    private fun leaveScan() {
        composeTestRule.onNodeWithText(composeTestRule.activity.getString(R.string.library)).performClick()
        composeTestRule.waitUntilDoesNotExist(hasTestTag(VIEWFINDER_TAG), TIMEOUT)
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PIXEL = 1f
    }
}
