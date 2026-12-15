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

package dev.tkuenneth.librarian.library

import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class BandSectionTest {

    private fun stored(id: Long, artist: String, album: String, kind: RecordKind = RecordKind.Lp) =
        StoredRecord(id, RecognizedRecord(artist, album, kind))

    @Test
    fun bands_areInAlphabeticalOrderWhateverTheirCaseOrAccents() {
        val bands = listOf(stored(1, "Zinc Parade", ALBUM), stored(2, "amber Tide", ALBUM), stored(3, "\u00c4ther Club", ALBUM), stored(4, "Bright Moth", ALBUM))
            .byBand()
            .map { it.band }
        assertEquals(listOf("amber Tide", "\u00c4ther Club", "Bright Moth", "Zinc Parade"), bands)
    }

    @Test
    fun albumsOfABand_areInAlphabeticalOrder() {
        val section = listOf(stored(1, BAND, "Yonder"), stored(2, BAND, "cinder"), stored(3, BAND, "Drift")).byBand().single()
        assertEquals(listOf("cinder", "Drift", "Yonder"), section.records.map { it.record.album })
    }

    @Test
    fun anLpAndASingleOfTheSameName_areListedLpFirst() {
        val section = listOf(stored(1, BAND, ALBUM, RecordKind.Single), stored(2, BAND, ALBUM)).byBand().single()
        assertEquals(listOf(RecordKind.Lp, RecordKind.Single), section.records.map { it.record.kind })
    }

    @Test
    fun aBandReadInDifferentCase_isOneSection() {
        val section = listOf(stored(1, BAND, "Drift"), stored(2, BAND.uppercase(), "Yonder")).byBand().single()
        assertEquals(BAND, section.band)
        assertEquals(2, section.records.size)
    }

    @Test
    fun withoutRecords_thereAreNoBands() = assertTrue(emptyList<StoredRecord>().byBand().isEmpty())

    private companion object {
        const val BAND = "The Paper Lanterns"
        const val ALBUM = "Night Ferry"
    }
}
