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
private fun Scan(state: ScanState, hasCameraPermission: Boolean = true) {
    LibrarianTheme {
        ScanScreen(
            hasCameraPermission = hasCameraPermission,
            cameraPermanentlyDenied = false,
            surfaceRequest = null,
            state = state,
            tapFocus = null,
            onRequestCameraPermission = {},
            onOpenSettings = {},
            onViewfinderSize = {},
            onTapToFocus = { _, _ -> },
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
fun ModelDownloading() = Scan(ScanState.ModelDownloading(HALF))

@PreviewTest
@Phone
@Composable
fun ModelStarting() = Scan(ScanState.ModelStarting)

@PreviewTest
@Phone
@Composable
fun ModelStartFailed() = Scan(ScanState.ModelStartFailed)

@PreviewTest
@Phone
@Composable
fun CameraPermission() = Scan(ScanState.Ready, hasCameraPermission = false)

@PreviewTest
@Phone
@Composable
fun NewRecord() = Scan(ScanState.New(record, cover()))

@PreviewTest
@Phone
@Composable
fun StoredRecord() = Scan(ScanState.Stored(record, cover()))

@PreviewTest
@Phone
@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT, fontScale = LARGE_FONT)
@Composable
fun NewSingle() = Scan(ScanState.New(record.copy(kind = RecordKind.Single), cover()))

private fun cover() = Bitmap.createBitmap(COVER_SIDE, COVER_SIDE, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }

private const val COVER_SIDE = 64
private const val HALF = 0.5f

@PreviewTest
@Preview(widthDp = COMPACT_WIDTH, heightDp = MEDIUM_HEIGHT, fontScale = LARGE_FONT)
@Composable
fun NewRecordWithLargeFont() = Scan(ScanState.New(record, cover()))
