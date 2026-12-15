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

package dev.tkuenneth.librarian.record

import androidx.annotation.StringRes
import dev.tkuenneth.librarian.R
import java.io.File

data class RecognizedRecord(val artist: String, val album: String, val kind: RecordKind) {

    val artistKey: String get() = artist.matchKey()

    val albumKey: String get() = album.matchKey()

    fun matches(other: RecognizedRecord): Boolean =
        artistKey == other.artistKey && albumKey == other.albumKey && kind == other.kind
}

enum class RecordKind(@param:StringRes val label: Int) {
    Lp(R.string.record_kind_lp),
    Single(R.string.record_kind_single),
}

data class StoredRecord(val id: Long, val record: RecognizedRecord, val cover: File? = null)

private fun String.matchKey(): String = trim().lowercase()
