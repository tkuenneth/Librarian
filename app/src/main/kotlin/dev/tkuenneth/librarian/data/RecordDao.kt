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

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import dev.tkuenneth.librarian.record.RecordKind
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {

    @Query("SELECT * FROM records ORDER BY id DESC")
    fun observeAll(): Flow<List<RecordEntity>>

    @Query("SELECT id FROM records WHERE artist_key = :artistKey AND album_key = :albumKey AND kind = :kind")
    suspend fun idOf(artistKey: String, albumKey: String, kind: RecordKind): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: RecordEntity): Long

    @Update(entity = RecordEntity::class, onConflict = OnConflictStrategy.IGNORE)
    suspend fun update(details: RecordDetails): Int

    @Query("SELECT cover FROM records WHERE id IN (:ids) AND cover IS NOT NULL")
    suspend fun coversOf(ids: Set<Long>): List<String>

    @Query("DELETE FROM records WHERE id IN (:ids)")
    suspend fun delete(ids: Set<Long>)
}
