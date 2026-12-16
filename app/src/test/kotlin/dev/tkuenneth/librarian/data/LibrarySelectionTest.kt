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

package dev.tkuenneth.librarian.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class LibrarySelectionTest {

    private val selection = LibrarySelection()

    @Test
    fun toggling_selectsAndDeselects() {
        selection.toggle(FIRST)
        selection.toggle(SECOND)
        assertEquals(setOf(FIRST, SECOND), selection.selectedIds.value)
        selection.toggle(FIRST)
        assertEquals(setOf(SECOND), selection.selectedIds.value)
    }

    @Test
    fun selecting_addsARecordAndLeavesASelectedOneAlone() {
        selection.select(FIRST)
        selection.select(SECOND)
        assertEquals(setOf(FIRST, SECOND), selection.selectedIds.value)
        selection.select(FIRST)
        assertEquals(setOf(FIRST, SECOND), selection.selectedIds.value)
    }

    @Test
    fun showing_selectsOnlyThatRecordAndAsksToRevealIt() {
        selection.toggle(FIRST)
        selection.show(SECOND)
        assertEquals(setOf(SECOND), selection.selectedIds.value)
        assertEquals(SECOND, selection.revealId.value)
    }

    @Test
    fun onceRevealed_theRecordStaysSelected() {
        selection.show(FIRST)
        selection.revealed()
        assertNull(selection.revealId.value)
        assertEquals(setOf(FIRST), selection.selectedIds.value)
    }

    @Test
    fun clearing_forgetsTheSelectionAndTheReveal() {
        selection.show(FIRST)
        selection.clear()
        assertTrue(selection.selectedIds.value.isEmpty())
        assertNull(selection.revealId.value)
    }

    private companion object {
        const val FIRST = 1L
        const val SECOND = 2L
    }
}
