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

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.LowWindows
import dev.tkuenneth.librarian.Phone
import dev.tkuenneth.librarian.TallWindows
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord

private val records = listOf(
    StoredRecord(2, RecognizedRecord(artist = "Velvet Antenna", album = "Glass Harbour", kind = RecordKind.Single)),
    StoredRecord(1, RecognizedRecord(artist = "The Paper Lanterns", album = "Night Ferry", kind = RecordKind.Lp)),
)

@PreviewTest
@TallWindows
@LowWindows
@Composable
fun LibraryWithRecords() = Library(records)

@PreviewTest
@Phone
@Composable
fun EmptyLibrary() = Library(emptyList())

@PreviewTest
@Phone
@Composable
fun LibraryWithASelectedRecord() = Library(records, selectedIds = setOf(records.first().id))

@Composable
private fun Library(records: List<StoredRecord>, selectedIds: Set<Long> = emptySet()) {
    LibrarianTheme {
        LibraryScreen(records = records, selectedIds = selectedIds, revealId = null, onToggleSelection = {}, onRevealed = {})
    }
}
