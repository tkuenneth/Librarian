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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SidePaddingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun anInsetWiderThanTheMargin_takesTheMarginsPlaceOnItsSideOnly() {
        show(WindowInsets(left = WIDE_INSET))

        assertEquals(WIDE_INSET to WIDTH - MARGIN, sidesOfTheContent())
    }

    @Test
    fun anInsetNarrowerThanTheMargin_leavesTheMargin() {
        show(WindowInsets(right = NARROW_INSET))

        assertEquals(MARGIN to WIDTH - MARGIN, sidesOfTheContent())
    }

    @Test
    fun withoutInsets_bothSidesGetTheMargin() {
        show(WindowInsets())

        assertEquals(MARGIN to WIDTH - MARGIN, sidesOfTheContent())
    }

    @Test
    fun anInsetAnotherPaneAlreadyKeepsClearOf_leavesTheMargin() {
        show(WindowInsets(left = WIDE_INSET), consumedOutside = WindowInsets(left = WIDE_INSET))

        assertEquals(MARGIN to WIDTH - MARGIN, sidesOfTheContent())
    }

    @Test
    fun contentThatKeepsClearOfTheSameInsetItself_isNotPushedInASecondTime() {
        show(WindowInsets(left = WIDE_INSET), contentModifier = Modifier.windowInsetsPadding(WindowInsets(left = WIDE_INSET)))

        assertEquals(WIDE_INSET to WIDTH - MARGIN, sidesOfTheContent())
    }

    @Test
    fun topAndBottomInsets_areLeftToTheCaller() {
        show(WindowInsets(top = WIDE_INSET, bottom = WIDE_INSET))

        val content = composeTestRule.onNodeWithTag(CONTENT).getUnclippedBoundsInRoot()
        assertEquals(0.dp to HEIGHT, content.top to content.bottom)
    }

    private fun sidesOfTheContent(): Pair<Dp, Dp> {
        val content = composeTestRule.onNodeWithTag(CONTENT).getUnclippedBoundsInRoot()
        return content.left to content.right
    }

    private fun show(insets: WindowInsets, consumedOutside: WindowInsets = WindowInsets(), contentModifier: Modifier = Modifier) {
        composeTestRule.setContent {
            Box(
                Modifier
                    .size(WIDTH, HEIGHT)
                    .consumeWindowInsets(consumedOutside)
                    .sidePadding(insets, MARGIN),
            ) {
                Box(contentModifier.fillMaxSize().testTag(CONTENT))
            }
        }
    }

    private companion object {
        const val CONTENT = "content"
        val WIDTH = 300.dp
        val HEIGHT = 200.dp
        val MARGIN = 24.dp
        val WIDE_INSET = 60.dp
        val NARROW_INSET = 10.dp
    }
}
