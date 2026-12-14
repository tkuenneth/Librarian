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

package dev.tkuenneth.librarian.testsupport

import android.graphics.Bitmap
import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import dev.tkuenneth.librarian.scan.MediaRecognizer
import dev.tkuenneth.librarian.scan.RecognizedMedia
import dev.tkuenneth.librarian.scan.ScanCamera
import javax.inject.Inject
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeScanCamera @Inject constructor() : ScanCamera {
    override val surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    override val frames = MutableSharedFlow<Bitmap>()
    val shownTo = mutableListOf<LifecycleOwner>()

    override suspend fun show(lifecycleOwner: LifecycleOwner) {
        shownTo += lifecycleOwner
        awaitCancellation()
    }
}

class FakeMediaRecognizer(
    override val isAvailable: Boolean = true,
    private val recognized: RecognizedMedia? = null,
) : MediaRecognizer {
    val frames = mutableListOf<Bitmap>()

    @Inject
    constructor() : this(isAvailable = false)

    override suspend fun recognize(frame: Bitmap): RecognizedMedia? {
        frames += frame
        return recognized
    }
}
