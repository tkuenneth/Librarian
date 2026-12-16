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

import android.graphics.Bitmap
import android.graphics.Color
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecognitionTest {

    private val frame = Bitmap.createBitmap(FRAME_SIDE, FRAME_SIDE, Bitmap.Config.ARGB_8888).apply {
        eraseColor(Color.BLACK)
        setPixel(COVER_START, COVER_START, Color.RED)
    }
    private val asked = mutableListOf<Pair<Bitmap, String>>()

    private suspend fun recognize(box: String, record: String = RECORD) = recognition(frame, KNOWN_ARTISTS) { picture, question ->
        asked += picture to question
        if (question == BOX_PROMPT) box else record
    }

    @Test
    fun theRecord_isAskedForOnTheCroppedCoverOnly() = runTest {
        val recognition = checkNotNull(recognize(BOX))
        assertEquals(listOf(BOX_PROMPT, recordPrompt(KNOWN_ARTISTS)), asked.map { it.second })
        assertSame(frame, asked.first().first)
        val cropped = asked.last().first
        assertEquals(COVER_SIDE, cropped.width)
        assertEquals(COVER_SIDE, cropped.height)
        assertEquals(Color.RED, cropped.getPixel(0, 0))
        assertEquals(NIGHT_FERRY, recognition.record)
        assertEquals(THUMBNAIL_SIDE, recognition.cover.width)
        assertEquals(THUMBNAIL_SIDE, recognition.cover.height)
    }

    @Test
    fun withoutACover_nothingIsRecognizedAndTheRecordIsNotAskedFor() = runTest {
        assertNull(recognize(box = "[]"))
        assertEquals(listOf(BOX_PROMPT), asked.map { it.second })
    }

    @Test
    fun aCoverTheModelCannotName_isNotRecognized() = runTest {
        assertNull(recognize(BOX, record = "{}"))
    }

    @Test
    fun theKnownArtists_areListedInTheQuestion() {
        assertTrue(recordPrompt(KNOWN_ARTISTS).contains("<known_artists>\n${NIGHT_FERRY.artist}\n${GLASS_HARBOUR.artist}\n</known_artists>"))
    }

    @Test
    fun withoutKnownArtists_theQuestionDoesNotMentionThem() {
        assertFalse(recordPrompt(emptyList()).contains("known"))
    }

    @Test
    fun ofTooManyKnownArtists_onlyTheFirstAreListed() {
        val artists = (0..MAX_KNOWN_ARTISTS).map { "Artist $it." }
        val prompt = recordPrompt(artists)
        assertTrue(prompt.contains(artists[MAX_KNOWN_ARTISTS - 1]))
        assertFalse(prompt.contains(artists[MAX_KNOWN_ARTISTS]))
    }

    private companion object {
        val KNOWN_ARTISTS = listOf(NIGHT_FERRY.artist, GLASS_HARBOUR.artist)
        const val FRAME_SIDE = 10
        const val COVER_START = 2
        const val COVER_SIDE = 6
        const val BOX = """[{"box_2d": [200, 200, 800, 800], "label": "vinyl record cover"}]"""
        val RECORD = """{"artist": "${NIGHT_FERRY.artist}", "album": "${NIGHT_FERRY.album}", "kind": "LP"}"""
    }
}
