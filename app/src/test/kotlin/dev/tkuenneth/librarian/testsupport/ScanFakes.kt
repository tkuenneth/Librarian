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
import dev.tkuenneth.librarian.scan.RecordRecognizer
import dev.tkuenneth.librarian.scan.ScanCamera
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeScanCamera @Inject constructor() : ScanCamera {
    override val surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    override val frames = MutableSharedFlow<Bitmap>()
    val shownTo = mutableListOf<LifecycleOwner>()

    override suspend fun show(lifecycleOwner: LifecycleOwner) {
        shownTo += lifecycleOwner
        awaitCancellation()
    }
}

class FakeRecordRecognizer @Inject constructor() : RecordRecognizer {
    var recognized: RecognizedRecord? = null
    var failure: Exception? = null
    val modelPaths = mutableListOf<String>()
    var closed = false

    override suspend fun recognize(modelPath: String, frame: Bitmap): RecognizedRecord? {
        modelPaths += modelPath
        failure?.let { throw it }
        return recognized
    }

    override fun close() {
        closed = true
    }
}

@Singleton
class FakeModelStore @Inject constructor() : ModelStore {
    override val state = MutableStateFlow<ModelState>(ModelState.Missing)
    var downloads = 0

    override suspend fun download() {
        downloads++
    }
}

@Singleton
class FakeRecordRepository @Inject constructor() : RecordRepository {
    override val records = MutableStateFlow<List<StoredRecord>>(emptyList())

    override suspend fun contains(record: RecognizedRecord): Boolean = records.value.any { it.record.matches(record) }

    override suspend fun save(record: RecognizedRecord) {
        if (!contains(record)) records.update { listOf(StoredRecord(it.size + 1L, record)) + it }
    }
}
