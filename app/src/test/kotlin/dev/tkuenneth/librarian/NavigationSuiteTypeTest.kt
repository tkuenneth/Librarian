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

import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class NavigationSuiteTypeTest {

    private fun window(widthDp: Int, heightDp: Int, tabletop: Boolean = false) = WindowAdaptiveInfo(
        windowSizeClass = WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(widthDp.toFloat(), heightDp.toFloat()),
        windowPosture = Posture(isTabletop = tabletop),
    )

    @Test
    fun aWideLowWindow_getsTheRail() {
        assertEquals(NavigationSuiteType.WideNavigationRailCollapsed, navigationSuiteType(window(WIDE, LOW)))
    }

    @Test
    fun aWideLowWindowOnAFoldableStandingOnATable_keepsGooglesChoice() {
        val tabletop = window(WIDE, LOW, tabletop = true)
        assertEquals(NavigationSuiteType.ShortNavigationBarMedium, navigationSuiteType(tabletop))
        assertEquals(NavigationSuiteScaffoldDefaults.navigationSuiteType(tabletop), navigationSuiteType(tabletop))
    }

    @Test
    fun aNarrowTallWindow_keepsGooglesChoice() {
        val phone = window(NARROW, TALL)
        assertEquals(NavigationSuiteType.ShortNavigationBarCompact, navigationSuiteType(phone))
    }

    @Test
    fun aNarrowLowWindow_keepsGooglesChoice() {
        val small = window(NARROW, LOW)
        assertEquals(NavigationSuiteScaffoldDefaults.navigationSuiteType(small), navigationSuiteType(small))
    }

    private companion object {
        const val NARROW = 400
        const val WIDE = 800
        const val LOW = 400
        const val TALL = 800
    }
}
