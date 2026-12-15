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
import dev.tkuenneth.librarian.record.RecognizedRecord

sealed interface ScanState {
    data object Ready : ScanState
    data object Recognizing : ScanState
    data object NotRecognized : ScanState
    data object ModelMissing : ScanState
    data class ModelDownloading(val fraction: Float?) : ScanState
    data object ModelStarting : ScanState
    data object ModelStartFailed : ScanState
    data class Stored(val record: RecognizedRecord, val cover: Bitmap? = null) : ScanState
    data class New(val record: RecognizedRecord, val cover: Bitmap? = null) : ScanState
    data object Failed : ScanState
}
