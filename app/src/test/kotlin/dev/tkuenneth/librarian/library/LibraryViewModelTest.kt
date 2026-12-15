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

import dev.tkuenneth.librarian.data.LibrarySelection
import dev.tkuenneth.librarian.testsupport.FakeRecordRepository
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.MainDispatcherRule
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(JUnit4::class)
class LibraryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRecordRepository()

    @Test
    fun savedRecords_arePublishedByBandAsTheyArrive() = runTest {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.bands.collect() }
        assertTrue(viewModel.bands.value.isEmpty())
        repository.save(NIGHT_FERRY)
        assertEquals(listOf(NIGHT_FERRY.artist), viewModel.bands.value.map { it.band })
        repository.save(GLASS_HARBOUR)
        assertEquals(listOf(NIGHT_FERRY.artist, GLASS_HARBOUR.artist), viewModel.bands.value.map { it.band })
    }

    @Test
    fun togglingARecord_selectsAndDeselectsIt() {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.toggleSelection(RECORD_ID)
        assertEquals(setOf(RECORD_ID), viewModel.selectedIds.value)
        viewModel.toggleSelection(RECORD_ID)
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    @Test
    fun aRecordToShow_isSelectedAndRevealedOnce() {
        val selection = LibrarySelection()
        val viewModel = LibraryViewModel(repository, selection)
        selection.show(RECORD_ID)
        assertEquals(RECORD_ID, viewModel.revealId.value)
        viewModel.revealed()
        assertNull(viewModel.revealId.value)
        assertEquals(setOf(RECORD_ID), viewModel.selectedIds.value)
    }

    private companion object {
        const val RECORD_ID = 7L
    }
}
