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

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class LibrarySelection @Inject constructor() {

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _revealId = MutableStateFlow<Long?>(null)
    val revealId: StateFlow<Long?> = _revealId.asStateFlow()

    fun toggle(id: Long) = _selectedIds.update { if (id in it) it - id else it + id }

    fun select(id: Long) = _selectedIds.update { it + id }

    fun clear() {
        _selectedIds.value = emptySet()
        _revealId.value = null
    }

    fun show(id: Long) {
        _selectedIds.value = setOf(id)
        _revealId.value = id
    }

    fun revealed() {
        _revealId.value = null
    }
}
