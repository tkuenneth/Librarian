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

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class ModelStateTest {

    @Test
    fun aFileOfTheModelsSize_isReady() {
        assertEquals(ModelState.Ready(PATH), modelState(PATH, MODEL_SIZE_BYTES, null))
    }

    @Test
    fun aFileOfAnotherSizeWithoutADownload_isMissing() {
        assertEquals(ModelState.Missing, modelState(PATH, MODEL_SIZE_BYTES - 1, null))
        assertEquals(ModelState.Missing, modelState(PATH, 0, null))
    }

    @Test
    fun aRunningDownload_reportsItsFraction() {
        assertEquals(
            ModelState.Downloading(QUARTER),
            modelState(PATH, MODEL_SIZE_BYTES / 4, DownloadProgress(MODEL_SIZE_BYTES / 4, MODEL_SIZE_BYTES)),
        )
    }

    @Test
    fun aRunningDownloadWhoseFileIsAlreadyReservedInFull_isStillDownloading() {
        assertEquals(
            ModelState.Downloading(QUARTER),
            modelState(PATH, MODEL_SIZE_BYTES, DownloadProgress(MODEL_SIZE_BYTES / 4, MODEL_SIZE_BYTES)),
        )
    }

    @Test
    fun aDownloadOfUnknownSize_reportsNoFraction() {
        assertEquals(ModelState.Downloading(null), modelState(PATH, 0, DownloadProgress(0, UNKNOWN_SIZE)))
    }

    private companion object {
        const val PATH = "/models/gemma.litertlm"
        const val QUARTER = 0.25f
        const val UNKNOWN_SIZE = -1L
    }
}
