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

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ScreenMarginTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun margin(): Dp {
        var margin = Dp.Unspecified
        composeTestRule.setContent { margin = screenMargin() }
        composeTestRule.waitForIdle()
        return margin
    }

    @Test
    @Config(qualifiers = "w599dp-h800dp")
    fun aCompactWindow_hasTheCompactMargin() {
        assertEquals(COMPACT_MARGIN, margin())
    }

    @Test
    @Config(qualifiers = "w600dp-h800dp")
    fun aMediumWindow_hasTheMediumMargin() {
        assertEquals(MEDIUM_MARGIN, margin())
    }
}
