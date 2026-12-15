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

import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class RecordAnswerTest {

    @Test
    fun anLp_isRead() {
        assertEquals(
            RecognizedRecord(ARTIST, ALBUM, RecordKind.Lp),
            parseRecord("""{"record": true, "artist": "$ARTIST", "album": "$ALBUM", "kind": "LP"}"""),
        )
    }

    @Test
    fun aSingle_isReadWhateverItsCase() {
        assertEquals(
            RecognizedRecord(ARTIST, ALBUM, RecordKind.Single),
            parseRecord("""{"record": true, "artist": "$ARTIST", "album": "$ALBUM", "kind": "single"}"""),
        )
    }

    @Test
    fun anUnknownKind_countsAsLp() {
        assertEquals(
            RecordKind.Lp,
            parseRecord("""{"record": true, "artist": "$ARTIST", "album": "$ALBUM", "kind": "EP"}""")?.kind,
        )
    }

    @Test
    fun anAnswerWrappedInText_isRead() {
        val answer = "```json\n{\"record\": true, \"artist\": \" $ARTIST \", \"album\": \"$ALBUM\", \"kind\": \"LP\", \"year\": 1984}\n```"
        assertEquals(RecognizedRecord(ARTIST, ALBUM, RecordKind.Lp), parseRecord(answer))
    }

    @Test
    fun noRecord_isNothing() {
        assertNull(parseRecord("""{"record": false}"""))
    }

    @Test
    fun aRecordWithoutArtistOrAlbum_isNothing() {
        assertNull(parseRecord("""{"record": true, "artist": "", "album": "$ALBUM", "kind": "LP"}"""))
        assertNull(parseRecord("""{"record": true, "artist": "$ARTIST", "album": " ", "kind": "LP"}"""))
    }

    @Test
    fun anAnswerThatIsNotJson_isNothing() {
        assertNull(parseRecord("I see a record by $ARTIST."))
        assertNull(parseRecord("""{"record": true, "artist": """))
        assertNull(parseRecord(""))
    }

    @Test
    fun aCoverBox_isReadAsSharesOfThePicture() {
        assertEquals(
            CoverBox(top = 0.1f, left = 0.2f, bottom = 0.6f, right = 0.9f),
            parseCoverBox("""{"record": true, "artist": "$ARTIST", "album": "$ALBUM", "box_2d": [100, 200, 600, 900]}"""),
        )
    }

    @Test
    fun aCoverBoxBeyondThePicture_isCutToIt() {
        assertEquals(
            CoverBox(top = 0f, left = 0f, bottom = 1f, right = 1f),
            parseCoverBox("""{"record": true, "box_2d": [-20, 0, 1200, 1000]}"""),
        )
    }

    @Test
    fun anAnswerWithoutAUsableCoverBox_hasNone() {
        assertNull(parseCoverBox("""{"record": true, "artist": "$ARTIST", "album": "$ALBUM"}"""))
        assertNull(parseCoverBox("""{"record": true, "box_2d": [100, 200, 600]}"""))
        assertNull(parseCoverBox("""{"record": true, "box_2d": [600, 200, 100, 900]}"""))
        assertNull(parseCoverBox("""{"record": true, "box_2d": [100, 900, 600, 200]}"""))
        assertNull(parseCoverBox("no json"))
    }

    @Test
    fun aRecordWithACoverBox_isStillRead() {
        assertEquals(
            RecognizedRecord(ARTIST, ALBUM, RecordKind.Lp),
            parseRecord("""{"record": true, "artist": "$ARTIST", "album": "$ALBUM", "kind": "LP", "box_2d": [1, 2, 3, 4]}"""),
        )
    }

    private companion object {
        const val ARTIST = "The Paper Lanterns"
        const val ALBUM = "Night Ferry"
    }
}
