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

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import dev.tkuenneth.librarian.COMPACT_WIDTH
import dev.tkuenneth.librarian.LARGE_FONT
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.LowWindows
import dev.tkuenneth.librarian.MEDIUM_HEIGHT
import dev.tkuenneth.librarian.Phone
import dev.tkuenneth.librarian.TallWindows
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind

private val record = RecognizedRecord(artist = "The Paper Lanterns", album = "Night Ferry", kind = RecordKind.Lp)

@Composable
private fun Scan(state: ScanState) {
    LibrarianTheme {
        ScanScreen(
            hasCameraPermission = true,
            cameraPermanentlyDenied = false,
            surfaceRequest = null,
            state = state,
            onRequestCameraPermission = {},
            onOpenSettings = {},
            onViewfinderSize = {},
            onDownloadModel = {},
            onCapture = {},
            onSave = {},
            onResume = {},
            onShowInLibrary = {},
        )
    }
}

@PreviewTest
@TallWindows
@Composable
fun ReadyInATallWindow() = Scan(ScanState.Ready)

@PreviewTest
@LowWindows
@Composable
fun ReadyInALowWindow() = Scan(ScanState.Ready)

@PreviewTest
@Phone
@Composable
fun Recognizing() = Scan(ScanState.Recognizing)

@PreviewTest
@Phone
@Composable
fun NotRecognized() = Scan(ScanState.NotRecognized)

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
@Phone
@Composable
fun NewRecordWithCover() = Scan(ScanState.New(record, cover = cover()))

@PreviewTest
@Phone
@Composable
fun StoredRecordWithCover() = Scan(ScanState.Stored(record, cover = cover()))

private fun cover() = Bitmap.createBitmap(COVER_SIDE, COVER_SIDE, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }

private const val COVER_SIDE = 64

@PreviewTest
@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT, fontScale = LARGE_FONT)
@Composable
fun NewRecordWithLargeFont() = Scan(ScanState.New(record))
