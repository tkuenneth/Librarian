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

package dev.tkuenneth.librarian

import android.content.Context
import android.view.WindowInsets
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutSheetsOnDeviceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theAboutSheets_scrollBehindTheNavigationBar_andEndAboveIt() {
        val decorView = composeTestRule.activity.window.decorView
        val navigationBar = checkNotNull(decorView.rootWindowInsets) { "The app's window has no insets yet" }
            .getInsets(WindowInsets.Type.navigationBars()).bottom
        assumeTrue("This device shows no navigation bar at the bottom", navigationBar > 0)
        composeTestRule.onNode(hasText(context.getString(R.string.library))).performClick()
        val about = hasContentDescription(context.getString(R.string.about))
        composeTestRule.waitUntilExactlyOneExists(about, TIMEOUT)

        composeTestRule.onNode(about).performClick()

        assertScrollsBehindTheBar("About", context.getString(R.string.license_note), decorView.height, navigationBar)

        composeTestRule.onNode(hasText(context.getString(R.string.open_source_licenses))).performScrollTo().performClick()

        assertScrollsBehindTheBar("The licences", A_LIBRARY_THE_APP_SHIPS, decorView.height, navigationBar)
    }

    private fun assertScrollsBehindTheBar(sheet: String, oneOfItsEntries: String, screenHeight: Int, navigationBar: Int) {
        val listWithThatEntry = hasScrollAction() and hasAnyDescendant(hasText(oneOfItsEntries))
        composeTestRule.waitUntilExactlyOneExists(listWithThatEntry, TIMEOUT)
        composeTestRule.waitForIdle()
        val viewport = composeTestRule.onNode(listWithThatEntry).fetchSemanticsNode()
        val list = SemanticsMatcher("is the list of $sheet") { it.id == viewport.id }
        assertEquals("$sheet does not scroll behind the navigation bar", screenHeight, viewport.bottomInWindow())

        var scrolls = 0
        while (!composeTestRule.onNode(list).fetchSemanticsNode().isAtItsEnd()) {
            assertTrue("$sheet did not reach its end within $MOST_SCROLLS scrolls", scrolls++ < MOST_SCROLLS)
            var scrolled = false
            composeTestRule.onNode(list).performSemanticsAction(SemanticsActions.ScrollBy) { scrolled = it(0f, viewport.size.height.toFloat()) }
            assertTrue("$sheet refused to scroll", scrolled)
            composeTestRule.waitForIdle()
        }

        val lastEntry = composeTestRule.onNode(list).fetchSemanticsNode().children.maxOf { it.bottomInWindow() }
        val aboveTheBar = screenHeight - navigationBar
        assertTrue("$sheet ends at $lastEntry px, behind the navigation bar that starts at $aboveTheBar px", lastEntry <= aboveTheBar)
    }

    private fun SemanticsNode.bottomInWindow() = (positionInWindow.y + size.height).roundToInt()

    private fun SemanticsNode.isAtItsEnd() = config[SemanticsProperties.VerticalScrollAxisRange].run { value() >= maxValue() }

    private companion object {
        const val MOST_SCROLLS = 100
        const val TIMEOUT = 15_000L
        const val A_LIBRARY_THE_APP_SHIPS = "AboutLibraries Core Library"
    }
}
