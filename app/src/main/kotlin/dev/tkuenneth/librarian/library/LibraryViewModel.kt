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
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: RecordRepository,
    private val selection: LibrarySelection,
) : ViewModel() {

    val bands: StateFlow<List<BandSection>> = repository.records
        .map { it.byBand() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val selectedIds: StateFlow<Set<Long>> = selection.selectedIds

    val revealId: StateFlow<Long?> = selection.revealId

    fun toggleSelection(id: Long) = selection.toggle(id)

    fun revealed() = selection.revealed()

    override fun onCleared() = selection.clear()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
