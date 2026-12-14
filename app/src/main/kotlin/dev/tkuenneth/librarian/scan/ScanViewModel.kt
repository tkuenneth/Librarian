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

import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val camera: ScanCamera,
    recognizer: MediaRecognizer,
) : ViewModel() {

    val surfaceRequest: StateFlow<SurfaceRequest?> = camera.surfaceRequest

    val recognized: StateFlow<RecognizedMedia?> =
        (if (recognizer.isAvailable) camera.frames else emptyFlow())
            .mapNotNull(recognizer::recognize)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    suspend fun showCamera(lifecycleOwner: LifecycleOwner) = camera.show(lifecycleOwner)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
