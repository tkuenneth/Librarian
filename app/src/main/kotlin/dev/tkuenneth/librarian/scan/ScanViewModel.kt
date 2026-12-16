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
import androidx.camera.viewfinder.core.FocusState
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tkuenneth.librarian.data.LibrarySelection
import dev.tkuenneth.librarian.data.RecordRepository
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TapFocus(val position: Offset, val isFocused: Boolean)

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

    private val overlay = MutableStateFlow<ScanState?>(null)
    private var waitingForPicture: Job? = null

    private val _tapFocus = MutableStateFlow<TapFocus?>(null)
    val tapFocus: StateFlow<TapFocus?> = _tapFocus.asStateFlow()
    private var tapFocusRelease: Job? = null

    val state: StateFlow<ScanState> = modelStore.state.flatMapLatest { model ->
        when (model) {
            ModelState.Missing -> flowOf(ScanState.ModelMissing)
            is ModelState.Downloading -> flowOf(ScanState.ModelDownloading(model.fraction))
            is ModelState.Ready -> recognizer.ready.flatMapLatest { ready ->
                if (ready) {
                    overlay.map { it ?: ScanState.Ready }
                } else {
                    start(model.path)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ScanState.ModelStarting)

    suspend fun showCamera(lifecycleOwner: LifecycleOwner, viewfinders: Flow<Viewfinder>) {
        _tapFocus.value = null
        camera.show(lifecycleOwner, viewfinders)
    }

    fun tapToFocus(position: Offset, focusState: Int) {
        if (focusState == FocusState.STARTED) {
            tapFocusRelease?.cancel()
            _tapFocus.value = TapFocus(position, isFocused = false)
            tapFocusRelease = viewModelScope.launch {
                delay(TAP_FOCUS_MILLIS)
                _tapFocus.value = null
            }
        } else if (_tapFocus.value?.position == position) {
            _tapFocus.value = if (focusState == FocusState.FOCUSED) TapFocus(position, isFocused = true) else null
        }
    }

    fun downloadModel() {
        viewModelScope.launch { modelStore.download() }
    }

    fun capture() {
        if (state.value != ScanState.Ready) return
        overlay.value = ScanState.Recognizing
        waitingForPicture = viewModelScope.launch {
            overlay.value = try {
                focus()
                val picture = camera.frames.first()
                waitingForPicture = null
                val recognition = recognizer.recognize(picture, knownArtists())
                when {
                    recognition == null -> ScanState.NotRecognized
                    records.contains(recognition.record) -> ScanState.Stored(recognition.record, recognition.cover)
                    else -> ScanState.New(recognition.record, recognition.cover)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                ScanState.Failed
            }
        }
    }

    fun save() {
        val new = overlay.value as? ScanState.New ?: return
        viewModelScope.launch {
            records.save(new.record, new.cover)
            resume()
        }
    }

    fun showInLibrary() {
        val stored = overlay.value as? ScanState.Stored ?: return
        viewModelScope.launch {
            records.idOf(stored.record)?.let(librarySelection::show)
            resume()
        }
    }

    fun resume() {
        overlay.value = null
    }

    override fun onCleared() = recognizer.close()

    fun stopWaitingForPicture() {
        waitingForPicture?.let {
            it.cancel()
            waitingForPicture = null
            resume()
        }
    }

    private suspend fun focus() {
        val tapped = tapFocus.first { it == null || it.isFocused }
        if (tapped == null) camera.focus()
    }

    private suspend fun knownArtists(): List<String> =
        records.records.first().map { it.record }.distinctBy { it.artistKey }.map { it.artist }

    private fun start(modelPath: String): Flow<ScanState> = flow<ScanState> {
        emit(ScanState.ModelStarting)
        recognizer.load(modelPath)
    }.catch {
        modelStore.refresh()
        emit(ScanState.ModelStartFailed)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

internal const val TAP_FOCUS_MILLIS = 2_000L
