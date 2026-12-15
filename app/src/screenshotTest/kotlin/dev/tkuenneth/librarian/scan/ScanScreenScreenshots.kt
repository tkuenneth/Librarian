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

package dev.tkuenneth.librarian.scan

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind

private const val COMPACT_WIDTH = 400
private const val MEDIUM_WIDTH = 610
private const val EXPANDED_WIDTH = 900
private const val COMPACT_HEIGHT = 400
private const val MEDIUM_HEIGHT = 500
private const val EXPANDED_HEIGHT = 1000
private const val LARGE_FONT = 1.5f

private val record = RecognizedRecord(artist = "The Paper Lanterns", album = "Night Ferry", kind = RecordKind.Lp)

@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = MEDIUM_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = MEDIUM_HEIGHT)
@Preview(widthDp = COMPACT_WIDTH, heightDp = EXPANDED_HEIGHT)
@Preview(widthDp = MEDIUM_WIDTH, heightDp = EXPANDED_HEIGHT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = EXPANDED_HEIGHT)
private annotation class TallWindows

@Preview(widthDp = COMPACT_WIDTH, heightDp = COMPACT_HEIGHT)
@Preview(widthDp = MEDIUM_WIDTH, heightDp = COMPACT_HEIGHT)
@Preview(widthDp = EXPANDED_WIDTH, heightDp = COMPACT_HEIGHT)
private annotation class LowWindows

@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT)
private annotation class Phone

@Composable
private fun Scan(state: ScanState, squareScanArea: Boolean = true) {
    LibrarianTheme {
        ScanScreen(
            hasCameraPermission = true,
            cameraPermanentlyDenied = false,
            squareScanArea = squareScanArea,
            surfaceRequest = null,
            state = state,
            onRequestCameraPermission = {},
            onOpenSettings = {},
            onViewfinderSize = {},
            onDownloadModel = {},
            onSave = {},
            onResume = {},
        )
    }
}

@PreviewTest
@TallWindows
@Composable
fun SquareScanArea() = Scan(ScanState.Scanning)

@PreviewTest
@LowWindows
@Composable
fun WholePreviewScanArea() = Scan(ScanState.Scanning, squareScanArea = false)

@PreviewTest
@Phone
@Composable
fun ModelMissing() = Scan(ScanState.ModelMissing)

@PreviewTest
@Phone
@Composable
fun ModelStarting() = Scan(ScanState.ModelStarting)

@PreviewTest
@Phone
@Composable
fun NewRecord() = Scan(ScanState.New(record))

@PreviewTest
@Phone
@Composable
fun StoredRecord() = Scan(ScanState.Stored(record))

@PreviewTest
@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT, fontScale = LARGE_FONT)
@Composable
fun NewRecordWithLargeFont() = Scan(ScanState.New(record))
