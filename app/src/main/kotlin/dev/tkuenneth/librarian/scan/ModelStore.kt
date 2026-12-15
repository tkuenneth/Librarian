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

import android.app.DownloadManager
import android.content.Context
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.di.IoDispatcher
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

sealed interface ModelState {
    data object Missing : ModelState
    data class Downloading(val fraction: Float?) : ModelState
    data class Ready(val path: String) : ModelState
}

interface ModelStore {
    val state: Flow<ModelState>
    suspend fun download()
    fun refresh()
}

data class DownloadProgress(val downloadedBytes: Long, val totalBytes: Long)

internal fun modelState(path: String, fileLength: Long, download: DownloadProgress?): ModelState = when {
    download != null && download.totalBytes > 0 ->
        ModelState.Downloading(download.downloadedBytes.toFloat() / download.totalBytes)
    download != null -> ModelState.Downloading(null)
    fileLength == MODEL_SIZE_BYTES -> ModelState.Ready(path)
    else -> ModelState.Missing
}

class DownloadManagerModelStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ModelStore {

    private val downloadManager = context.getSystemService(DownloadManager::class.java)
    private val requests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: Flow<ModelState> = requests.flatMapLatest {
        flow {
            do {
                val current = read()
                emit(current)
                delay(POLL_MILLIS)
            } while (current is ModelState.Downloading)
        }
    }.distinctUntilChanged().flowOn(ioDispatcher)

    override suspend fun download() {
        withContext(ioDispatcher) {
            if (read() == ModelState.Missing) {
                modelFile().delete()
                downloadManager.enqueue(
                    DownloadManager.Request(MODEL_URL.toUri())
                        .setTitle(context.getString(R.string.model_download_title))
                        .setDestinationInExternalFilesDir(context, null, MODEL_FILE_NAME)
                        .setAllowedOverMetered(false)
                )
            }
        }
        refresh()
    }

    override fun refresh() = requests.update { it + 1 }

    private fun modelFile() = File(context.getExternalFilesDir(null), MODEL_FILE_NAME)

    private fun read(): ModelState {
        val file = modelFile()
        return modelState(file.path, file.length(), activeDownload())
    }

    private fun activeDownload(): DownloadProgress? {
        val query = DownloadManager.Query().setFilterByStatus(
            DownloadManager.STATUS_PENDING or DownloadManager.STATUS_RUNNING or DownloadManager.STATUS_PAUSED
        )
        return downloadManager.query(query)?.use { cursor ->
            if (cursor.moveToFirst()) {
                DownloadProgress(
                    cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                    cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                )
            } else {
                null
            }
        }
    }

    private companion object {
        const val POLL_MILLIS = 1_000L
    }
}

const val MODEL_SIZE_BYTES = 2_481_831_936L
private const val MODEL_FILE_NAME = "gemma-4-E2B-it.litertlm"
private const val MODEL_REVISION = "ee5aff3ceb300961612fa38b314dd4ff8dfabea0"
private const val MODEL_URL =
    "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/$MODEL_REVISION/$MODEL_FILE_NAME"
