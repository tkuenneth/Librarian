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
import dev.tkuenneth.librarian.library.LibraryViewModel.Companion.COVER_SHOWN_MILLIS
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.StoredRecord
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
import org.junit.Assert.assertFalse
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
        assertEquals(emptyList<BandSection>(), viewModel.bands.value)
        repository.save(NIGHT_FERRY)
        assertEquals(listOf(NIGHT_FERRY.artist), viewModel.bands.value?.map { it.band })
        repository.save(GLASS_HARBOUR)
        assertEquals(listOf(NIGHT_FERRY.artist, GLASS_HARBOUR.artist), viewModel.bands.value?.map { it.band })
    }

    @Test
    fun beforeTheRecordsHaveArrived_thereAreNoBandsYet() {
        assertNull(LibraryViewModel(repository, LibrarySelection()).bands.value)
    }

    @Test
    fun aShownCover_disappearsAfterItsTime() = runTest {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.showCover(GLASS_HARBOUR_STORED)
        testScheduler.advanceTimeBy(COVER_SHOWN_MILLIS)
        assertEquals(GLASS_HARBOUR_STORED, viewModel.shownCover.value)
        testScheduler.advanceTimeBy(1)
        testScheduler.runCurrent()
        assertNull(viewModel.shownCover.value)
    }

    @Test
    fun aCoverShownAfterAnotherWasClosed_getsItsFullTime() = runTest {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.showCover(GLASS_HARBOUR_STORED)
        testScheduler.advanceTimeBy(COVER_SHOWN_MILLIS / 2)
        viewModel.hideCover()
        assertNull(viewModel.shownCover.value)
        viewModel.showCover(NIGHT_FERRY_STORED)
        testScheduler.advanceTimeBy(COVER_SHOWN_MILLIS)
        assertEquals(NIGHT_FERRY_STORED, viewModel.shownCover.value)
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
    fun selectingARecord_addsItToTheSelection() {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.toggleSelection(RECORD_ID)
        viewModel.select(RECORD_ID + 1)
        assertEquals(setOf(RECORD_ID, RECORD_ID + 1), viewModel.selectedIds.value)
    }

    @Test
    fun clearingTheSelection_deselectsEveryRecord() {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.toggleSelection(RECORD_ID)
        viewModel.toggleSelection(RECORD_ID + 1)
        viewModel.clearSelection()
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    @Test
    fun deletingTheSelection_asksFirstAndRemovesOnlyTheSelectedRecords() = runTest {
        repository.save(NIGHT_FERRY)
        repository.save(GLASS_HARBOUR)
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.toggleSelection(checkNotNull(repository.idOf(NIGHT_FERRY)))
        viewModel.showDeleteDialog()
        assertTrue(viewModel.deleteDialogVisible.value)
        assertEquals(2, repository.records.value.size)
        viewModel.deleteSelected()
        assertEquals(listOf(GLASS_HARBOUR), repository.records.value.map { it.record })
        assertFalse(viewModel.deleteDialogVisible.value)
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    @Test
    fun cancellingTheDeletion_keepsTheRecordsAndTheSelection() = runTest {
        repository.save(NIGHT_FERRY)
        val id = checkNotNull(repository.idOf(NIGHT_FERRY))
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.toggleSelection(id)
        viewModel.showDeleteDialog()
        viewModel.dismissDeleteDialog()
        assertFalse(viewModel.deleteDialogVisible.value)
        assertEquals(listOf(NIGHT_FERRY), repository.records.value.map { it.record })
        assertEquals(setOf(id), viewModel.selectedIds.value)
    }

    private suspend fun editing(record: RecognizedRecord): LibraryViewModel {
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        viewModel.toggleSelection(checkNotNull(repository.idOf(record)))
        viewModel.showEditDialog()
        return viewModel
    }

    @Test
    fun savingAnEdit_changesTheRecordClosesTheDialogAndEndsTheSelection() = runTest {
        repository.save(NIGHT_FERRY)
        repository.save(GLASS_HARBOUR)
        val viewModel = editing(NIGHT_FERRY)
        assertEquals(NIGHT_FERRY, viewModel.edit.value?.stored?.record)
        viewModel.saveEdit(DAY_FERRY)
        assertEquals(setOf(DAY_FERRY, GLASS_HARBOUR), repository.records.value.map { it.record }.toSet())
        assertNull(viewModel.edit.value)
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    @Test
    fun anEditWithTheNamesOfAnotherRecord_isRefusedAndKeepsTheDialogAndTheSelection() = runTest {
        repository.save(NIGHT_FERRY)
        repository.save(DAY_FERRY)
        val viewModel = editing(NIGHT_FERRY)
        viewModel.saveEdit(DAY_FERRY)
        assertEquals(DAY_FERRY, viewModel.edit.value?.alreadyStored)
        assertEquals(setOf(NIGHT_FERRY, DAY_FERRY), repository.records.value.map { it.record }.toSet())
        assertEquals(setOf(repository.idOf(NIGHT_FERRY)), viewModel.selectedIds.value)
    }

    @Test
    fun cancellingAnEdit_keepsTheRecordAndTheSelection() = runTest {
        repository.save(NIGHT_FERRY)
        val viewModel = editing(NIGHT_FERRY)
        viewModel.dismissEditDialog()
        assertNull(viewModel.edit.value)
        assertEquals(setOf(repository.idOf(NIGHT_FERRY)), viewModel.selectedIds.value)
        assertEquals(listOf(NIGHT_FERRY), repository.records.value.map { it.record })
    }

    @Test
    fun severalSelectedRecords_cannotBeEdited() = runTest {
        repository.save(NIGHT_FERRY)
        repository.save(GLASS_HARBOUR)
        val viewModel = LibraryViewModel(repository, LibrarySelection())
        repository.records.value.forEach { viewModel.toggleSelection(it.id) }
        viewModel.showEditDialog()
        assertNull(viewModel.edit.value)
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
        val GLASS_HARBOUR_STORED = StoredRecord(RECORD_ID, GLASS_HARBOUR)
        val NIGHT_FERRY_STORED = StoredRecord(RECORD_ID + 1, NIGHT_FERRY)
        val DAY_FERRY = NIGHT_FERRY.copy(album = "Day Ferry")
    }
}
