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

package dev.tkuenneth.librarian.data

import android.graphics.Bitmap
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.StoredRecord
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface RecordRepository {
    val records: Flow<List<StoredRecord>>
    suspend fun contains(record: RecognizedRecord): Boolean
    suspend fun idOf(record: RecognizedRecord): Long?
    suspend fun save(record: RecognizedRecord, cover: Bitmap? = null)
    suspend fun update(id: Long, record: RecognizedRecord): Boolean
    suspend fun delete(ids: Set<Long>)
}

class RoomRecordRepository @Inject constructor(
    private val dao: RecordDao,
    private val covers: CoverStore,
) : RecordRepository {

    override val records: Flow<List<StoredRecord>> = dao.observeAll().map { entities ->
        entities.map { StoredRecord(it.id, RecognizedRecord(it.artist, it.album, it.kind), it.cover?.let(covers::file)) }
    }

    override suspend fun contains(record: RecognizedRecord): Boolean = idOf(record) != null

    override suspend fun idOf(record: RecognizedRecord): Long? =
        dao.idOf(record.artistKey, record.albumKey, record.kind)

    override suspend fun save(record: RecognizedRecord, cover: Bitmap?) {
        val coverName = cover?.let { covers.save(it) }
        val id = dao.insert(
            RecordEntity(
                artist = record.artist.trim(),
                album = record.album.trim(),
                kind = record.kind,
                artistKey = record.artistKey,
                albumKey = record.albumKey,
                cover = coverName,
            )
        )
        if (id == NOT_INSERTED && coverName != null) covers.delete(coverName)
    }

    override suspend fun update(id: Long, record: RecognizedRecord): Boolean = dao.update(
        RecordDetails(
            id = id,
            artist = record.artist.trim(),
            album = record.album.trim(),
            kind = record.kind,
            artistKey = record.artistKey,
            albumKey = record.albumKey,
        )
    ) > 0

    override suspend fun delete(ids: Set<Long>) {
        val coverNames = dao.coversOf(ids)
        dao.delete(ids)
        coverNames.forEach { covers.delete(it) }
    }

    private companion object {
        const val NOT_INSERTED = -1L
    }
}
