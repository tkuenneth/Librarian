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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tkuenneth.librarian.data.LibrarySelection
import dev.tkuenneth.librarian.data.RecordRepository
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.StoredRecord
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecordEdit(val stored: StoredRecord, val alreadyStored: RecognizedRecord? = null)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: RecordRepository,
    private val selection: LibrarySelection,
) : ViewModel() {

    val bands: StateFlow<List<BandSection>?> = repository.records
        .map { it.byBand() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val selectedIds: StateFlow<Set<Long>> = selection.selectedIds

    val revealId: StateFlow<Long?> = selection.revealId

    private val _deleteDialogVisible = MutableStateFlow(false)
    val deleteDialogVisible: StateFlow<Boolean> = _deleteDialogVisible.asStateFlow()

    private val _edit = MutableStateFlow<RecordEdit?>(null)
    val edit: StateFlow<RecordEdit?> = _edit.asStateFlow()

    private val _shownCover = MutableStateFlow<StoredRecord?>(null)
    val shownCover: StateFlow<StoredRecord?> = _shownCover.asStateFlow()

    private var coverTimeout: Job? = null

    fun showCover(stored: StoredRecord) {
        coverTimeout?.cancel()
        _shownCover.value = stored
        coverTimeout = viewModelScope.launch {
            delay(COVER_SHOWN_MILLIS)
            _shownCover.value = null
        }
    }

    fun hideCover() {
        coverTimeout?.cancel()
        _shownCover.value = null
    }

    fun toggleSelection(id: Long) = selection.toggle(id)

    fun select(id: Long) = selection.select(id)

    fun clearSelection() = selection.clear()

    fun showEditDialog() {
        viewModelScope.launch {
            val stored = repository.records.first().singleOrNull { it.id in selectedIds.value }
            _edit.value = stored?.let { RecordEdit(it) }
        }
    }

    fun dismissEditDialog() {
        _edit.value = null
    }

    fun saveEdit(record: RecognizedRecord) {
        val edit = _edit.value ?: return
        viewModelScope.launch {
            if (repository.update(edit.stored.id, record)) {
                dismissEditDialog()
                clearSelection()
            } else {
                _edit.value = edit.copy(alreadyStored = record)
            }
        }
    }

    fun showDeleteDialog() {
        _deleteDialogVisible.value = true
    }

    fun dismissDeleteDialog() {
        _deleteDialogVisible.value = false
    }

    fun deleteSelected() {
        val ids = selectedIds.value
        dismissDeleteDialog()
        clearSelection()
        viewModelScope.launch { repository.delete(ids) }
    }

    fun revealed() = selection.revealed()

    override fun onCleared() = selection.clear()

    companion object {
        internal const val COVER_SHOWN_MILLIS = 5_000L
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
