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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.android.tools.screenshot.PreviewTest
import dev.tkuenneth.librarian.COMPACT_WIDTH
import dev.tkuenneth.librarian.EXPANDED_WIDTH
import dev.tkuenneth.librarian.EXPANDED_HEIGHT
import dev.tkuenneth.librarian.LARGE_FONT
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.LowWindows
import dev.tkuenneth.librarian.Phone
import dev.tkuenneth.librarian.TallWindows
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import java.io.File

private val COVER = File("cover.jpg")
private const val COVER_COLOR = 0xFF7A5C3E.toInt()
private const val LARGE_WIDTH = 1200
private const val HEIGHT_ABOVE_A_KEYBOARD = 150

private fun stored(id: Long, artist: String, album: String, kind: RecordKind) =
    StoredRecord(id, RecognizedRecord(artist, album, kind), COVER)

private val records = listOf(
    stored(1, "Velvet Antenna", "Glass Harbour", RecordKind.Single),
    stored(2, "The Paper Lanterns", "Windowsill", RecordKind.Lp),
    stored(3, "The Paper Lanterns", "Night Ferry", RecordKind.Lp),
    stored(4, "The Paper Lanterns", "Quiet Machines of the Northern Railway", RecordKind.Lp),
    stored(5, "The Paper Lanterns", "Salt and Copper", RecordKind.Single),
    stored(6, "The Paper Lanterns", "Afternoon Radio", RecordKind.Lp),
)

@PreviewTest
@TallWindows
@LowWindows
@Preview(widthDp = LARGE_WIDTH, heightDp = EXPANDED_HEIGHT)
@Composable
fun LibraryWithRecords() = Library(records)

@PreviewTest
@Phone
@Composable
fun EmptyLibrary() = Library(emptyList())

@PreviewTest
@Phone
@Composable
fun LibraryWithASelectedRecord() = Library(records, selectedIds = setOf(records.last().id))

@PreviewTest
@Preview(widthDp = COMPACT_WIDTH, heightDp = EXPANDED_HEIGHT, fontScale = LARGE_FONT)
@Composable
fun LibraryWithLargeFont() = Library(records)

@PreviewTest
@Phone
@LowWindows
@Preview(widthDp = COMPACT_WIDTH, heightDp = EXPANDED_HEIGHT, fontScale = LARGE_FONT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = HEIGHT_ABOVE_A_KEYBOARD)
@Composable
fun EditingARecord() = Library(records, selectedIds = setOf(1), edit = RecordEdit(records.first()))

@PreviewTest
@Phone
@Composable
fun EditingARecordWithTheNamesOfAnother() =
    Library(records, selectedIds = setOf(1), edit = RecordEdit(records.first(), alreadyStored = records.first().record))

@PreviewTest
@Phone
@Composable
fun DeletingRecords() = Library(records, selectedIds = setOf(1, 2), deleteDialogVisible = true)

@PreviewTest
@Phone
@LowWindows
@Composable
fun ShowingACover() = Library(records, shownCover = records.first())

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun Library(
    records: List<StoredRecord>,
    selectedIds: Set<Long> = emptySet(),
    edit: RecordEdit? = null,
    deleteDialogVisible: Boolean = false,
    shownCover: StoredRecord? = null,
) {
    LibrarianTheme {
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { ColorImage(COVER_COLOR) }) {
            LibraryScreen(
                bands = records.byBand(),
                selectedIds = selectedIds,
                revealId = null,
                edit = edit,
                deleteDialogVisible = deleteDialogVisible,
                shownCover = shownCover,
                onShowCover = {},
                onHideCover = {},
                onToggleSelection = {},
                onSelect = {},
                onClearSelection = {},
                onEdit = {},
                onSaveEdit = {},
                onDismissEdit = {},
                onDelete = {},
                onConfirmDelete = {},
                onDismissDelete = {},
                onRevealed = {},
            )
        }
    }
}
