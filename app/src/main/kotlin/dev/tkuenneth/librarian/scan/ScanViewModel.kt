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
import dev.tkuenneth.librarian.data.RecordRepository
import dev.tkuenneth.librarian.record.RecognizedRecord
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val camera: ScanCamera,
    private val modelStore: ModelStore,
    private val recognizer: RecordRecognizer,
    private val records: RecordRepository,
) : ViewModel() {

    val surfaceRequest: StateFlow<SurfaceRequest?> = camera.surfaceRequest

    private val found = MutableStateFlow<ScanState?>(null)
    private var ignored: RecognizedRecord? = null

    val state: StateFlow<ScanState> = modelStore.state.flatMapLatest { model ->
        when (model) {
            ModelState.Missing -> flowOf(ScanState.ModelMissing)
            is ModelState.Downloading -> flowOf(ScanState.ModelDownloading(model.fraction))
            is ModelState.Ready -> found.flatMapLatest { overlay -> overlay?.let(::flowOf) ?: scan(model.path) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ScanState.Scanning)

    suspend fun showCamera(lifecycleOwner: LifecycleOwner) = camera.show(lifecycleOwner)

    fun downloadModel() {
        viewModelScope.launch { modelStore.download() }
    }

    fun save() {
        val new = found.value as? ScanState.New ?: return
        viewModelScope.launch {
            records.save(new.record)
            found.value = ScanState.Stored(new.record)
        }
    }

    fun resume() {
        ignored = when (val overlay = found.value) {
            is ScanState.Stored -> overlay.record
            is ScanState.New -> overlay.record
            else -> ignored
        }
        found.value = null
    }

    override fun onCleared() = recognizer.close()

    private fun scan(modelPath: String): Flow<ScanState> = flow<ScanState> {
        emit(ScanState.Scanning)
        camera.frames.collect { frame ->
            val record = recognizer.recognize(modelPath, frame)
            when {
                record == null -> ignored = null
                ignored?.matches(record) == true -> Unit
                else -> found.value = if (records.contains(record)) ScanState.Stored(record) else ScanState.New(record)
            }
        }
    }.catch { emit(ScanState.Failed) }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
