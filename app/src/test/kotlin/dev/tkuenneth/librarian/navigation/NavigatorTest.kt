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

package dev.tkuenneth.librarian.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {

    private val backStack = mutableListOf<NavKey>(Scan)
    private val navigator = Navigator(backStack, startRoute = Scan)

    @Test
    fun theStartRoute_isCurrentAtFirst() {
        assertEquals(Scan, navigator.current)
    }

    @Test
    fun selectingAnotherDestination_putsItAboveTheStartRoute() {
        navigator.select(Library)

        assertEquals(listOf(Scan, Library), backStack)
        assertEquals(Library, navigator.current)
    }

    @Test
    fun selectingTheSameDestinationTwice_keepsItOnce() {
        navigator.select(Library)
        navigator.select(Library)

        assertEquals(listOf(Scan, Library), backStack)
    }

    @Test
    fun selectingTheStartRoute_leavesOnlyTheStartRoute() {
        navigator.select(Library)
        navigator.select(Scan)

        assertEquals(listOf<NavKey>(Scan), backStack)
    }

    @Test
    fun goingBack_returnsToTheStartRoute() {
        navigator.select(Library)
        navigator.goBack()

        assertEquals(listOf<NavKey>(Scan), backStack)
    }

    @Test
    fun goingBackOnTheStartRoute_keepsIt() {
        navigator.goBack()

        assertEquals(listOf<NavKey>(Scan), backStack)
    }
}
