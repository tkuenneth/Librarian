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
import dev.tkuenneth.librarian.data.LibrarySelection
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val camera: ScanCamera,
    private val modelStore: ModelStore,
    private val recognizer: RecordRecognizer,
    private val records: RecordRepository,
    private val librarySelection: LibrarySelection,
) : ViewModel() {

    val surfaceRequest: StateFlow<SurfaceRequest?> = camera.surfaceRequest

    private val session = MutableStateFlow(Session())

    val state: StateFlow<ScanState> = modelStore.state.flatMapLatest { model ->
        when (model) {
            ModelState.Missing -> flowOf(ScanState.ModelMissing)
            is ModelState.Downloading -> flowOf(ScanState.ModelDownloading(model.fraction))
            is ModelState.Ready -> recognizer.ready.flatMapLatest { ready ->
                if (ready) {
                    session.flatMapLatest { current -> current.overlay?.let(::flowOf) ?: scan(current.ignored) }
                } else {
                    start(model.path)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ScanState.Scanning)

    suspend fun showCamera(lifecycleOwner: LifecycleOwner, viewfinder: Viewfinder) =
        camera.show(lifecycleOwner, viewfinder)

    fun downloadModel() {
        viewModelScope.launch { modelStore.download() }
    }

    fun save() {
        val new = session.value.overlay as? ScanState.New ?: return
        viewModelScope.launch {
            records.save(new.record, new.cover)
            session.update { Session(ignored = new.record) }
        }
    }

    fun showInLibrary() {
        val stored = session.value.overlay as? ScanState.Stored ?: return
        viewModelScope.launch {
            records.idOf(stored.record)?.let(librarySelection::show)
            resume()
        }
    }

    fun resume() = session.update { Session(ignored = (it.overlay as? ScanState.Found)?.record ?: it.ignored) }

    fun feedbackGiven() = session.update {
        it.copy(
            overlay = when (val overlay = it.overlay) {
                is ScanState.Stored -> overlay.copy(feedbackPending = false)
                is ScanState.New -> overlay.copy(feedbackPending = false)
                else -> overlay
            }
        )
    }

    override fun onCleared() = recognizer.close()

    private fun start(modelPath: String): Flow<ScanState> = flow<ScanState> {
        emit(ScanState.ModelStarting)
        recognizer.load(modelPath)
    }.catch {
        modelStore.refresh()
        emit(ScanState.ModelStartFailed)
    }

    private fun scan(ignored: RecognizedRecord?): Flow<ScanState> = flow<ScanState> {
        emit(ScanState.Scanning)
        camera.frames.collect { frame ->
            val recognition = recognizer.recognize(frame)
            val record = recognition?.record
            when {
                record == null -> if (ignored != null) session.update { it.copy(ignored = null) }
                ignored?.matches(record) == true -> Unit
                records.contains(record) -> session.update {
                    it.copy(overlay = ScanState.Stored(record, feedbackPending = true, cover = recognition.cover))
                }
                else -> session.update {
                    it.copy(overlay = ScanState.New(record, feedbackPending = true, cover = recognition.cover))
                }
            }
        }
    }.catch { emit(ScanState.Failed) }

    private data class Session(val overlay: ScanState? = null, val ignored: RecognizedRecord? = null)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
