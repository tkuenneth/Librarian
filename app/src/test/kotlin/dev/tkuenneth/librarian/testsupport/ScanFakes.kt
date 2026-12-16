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
import dev.tkuenneth.librarian.data.RecordRepository
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.scan.ModelState
import dev.tkuenneth.librarian.scan.ModelStore
import dev.tkuenneth.librarian.scan.Recognition
import dev.tkuenneth.librarian.scan.RecordRecognizer
import dev.tkuenneth.librarian.scan.ScanCamera
import dev.tkuenneth.librarian.scan.Viewfinder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

@Singleton
class FakeScanCamera @Inject constructor() : ScanCamera {
    override val surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    override val frames = MutableSharedFlow<Bitmap>()
    val shownTo = mutableListOf<LifecycleOwner>()
    val viewfinders = mutableListOf<Viewfinder>()
    var isShown = false
        private set
    val focusGate = MutableStateFlow(true)
    var focusRequests = 0
        private set

    override suspend fun focus() {
        focusRequests++
        focusGate.first { it }
    }

    override suspend fun show(lifecycleOwner: LifecycleOwner, viewfinders: Flow<Viewfinder>) {
        shownTo += lifecycleOwner
        isShown = true
        try {
            viewfinders.collect { this.viewfinders += it }
        } finally {
            isShown = false
        }
    }
}

class FakeRecordRecognizer @Inject constructor() : RecordRecognizer {
    override val ready = MutableStateFlow(false)
    var recognized: RecognizedRecord? = null
    var cover: Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    var failure: Exception? = null
    var loadFailure: Exception? = null
    val loadGate = MutableStateFlow(true)
    val modelPaths = mutableListOf<String>()
    var recognitions = 0
    var knownArtists = emptyList<String>()
    var closed = false

    override suspend fun load(modelPath: String) {
        modelPaths += modelPath
        loadGate.first { it }
        loadFailure?.let { throw it }
        ready.value = true
    }

    override suspend fun recognize(frame: Bitmap, knownArtists: List<String>): Recognition? {
        recognitions++
        this.knownArtists = knownArtists
        failure?.let { throw it }
        return recognized?.let { Recognition(it, cover) }
    }

    override fun close() {
        closed = true
    }
}

@Singleton
class FakeModelStore @Inject constructor() : ModelStore {
    override val state = MutableStateFlow<ModelState>(ModelState.Missing)
    var downloads = 0
    var refreshes = 0

    override suspend fun download() {
        downloads++
    }

    override fun refresh() {
        refreshes++
    }
}

@Singleton
class FakeRecordRepository @Inject constructor() : RecordRepository {
    override val records = MutableStateFlow<List<StoredRecord>>(emptyList())

    override suspend fun contains(record: RecognizedRecord): Boolean = idOf(record) != null

    override suspend fun idOf(record: RecognizedRecord): Long? =
        records.value.firstOrNull { it.record.key() == record.key() }?.id

    private fun RecognizedRecord.key() = Triple(artistKey, albumKey, kind)

    val covers = mutableMapOf<RecognizedRecord, Bitmap?>()

    override suspend fun save(record: RecognizedRecord, cover: Bitmap?) {
        if (!contains(record)) {
            covers[record] = cover
            records.update { listOf(StoredRecord(it.size + 1L, record)) + it }
        }
    }

    override suspend fun update(id: Long, record: RecognizedRecord): Boolean {
        if (idOf(record).let { it != null && it != id }) return false
        records.update { stored -> stored.map { if (it.id == id) it.copy(record = record) else it } }
        return true
    }

    override suspend fun delete(ids: Set<Long>) = records.update { stored -> stored.filterNot { it.id in ids } }
}
