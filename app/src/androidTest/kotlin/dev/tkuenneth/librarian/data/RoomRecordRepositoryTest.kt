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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RoomRecordRepositoryTest {

    private lateinit var database: LibrarianDatabase
    private lateinit var repository: RoomRecordRepository

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val testDispatcher = UnconfinedTestDispatcher()
    private val coverFolder = File(context.filesDir, COVER_FOLDER)

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder<LibrarianDatabase>(context).setDriver(BundledSQLiteDriver()).build()
        repository = RoomRecordRepository(database.recordDao(), CoverStore(context, testDispatcher))
    }

    @After
    fun closeDatabase() {
        database.close()
        coverFolder.deleteRecursively()
    }

    @Test
    fun aSavedCover_isKeptAsAPictureWithTheRecord() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY, cover())
        val stored = checkNotNull(repository.records.first().single().cover)
        val picture = BitmapFactory.decodeFile(stored.path)
        assertEquals(COVER_WIDTH, picture.width)
        assertEquals(COVER_HEIGHT, picture.height)
    }

    @Test
    fun aRecordSavedWithoutACover_hasNone() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY)
        assertNull(repository.records.first().single().cover)
    }

    @Test
    fun savingTheSameRecordTwice_keepsOneCover() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY, cover())
        repository.save(NIGHT_FERRY, cover())
        assertEquals(1, coverFolder.list()?.size)
    }

    @Test
    fun aSavedRecord_hasAnIdAndAnUnknownOneHasNone() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY)
        assertEquals(repository.records.first().single().id, repository.idOf(NIGHT_FERRY))
        assertNull(repository.idOf(NIGHT_FERRY.copy(album = "Day Ferry")))
    }

    private fun cover() = Bitmap.createBitmap(COVER_WIDTH, COVER_HEIGHT, Bitmap.Config.ARGB_8888)

    @Test
    fun anEmptyLibrary_containsNothing() = runTest(testDispatcher) {
        assertFalse(repository.contains(NIGHT_FERRY))
        assertTrue(repository.records.first().isEmpty())
    }

    @Test
    fun aSavedRecord_isFoundWhateverItsCaseAndSpaces() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY)
        assertTrue(repository.contains(NIGHT_FERRY))
        assertTrue(repository.contains(RecognizedRecord(" THE PAPER LANTERNS ", "night ferry", RecordKind.Lp)))
        assertTrue(repository.contains(RecognizedRecord("Élan Vital", "Über", RecordKind.Lp).also { repository.save(it) }.copy(artist = "éLAN vital", album = "ÜBER")))
    }

    @Test
    fun anotherKindOrAlbum_isNotFound() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY)
        assertFalse(repository.contains(NIGHT_FERRY.copy(kind = RecordKind.Single)))
        assertFalse(repository.contains(NIGHT_FERRY.copy(album = "Day Ferry")))
        assertFalse(repository.contains(NIGHT_FERRY.copy(artist = "The Paper Lantern")))
    }

    @Test
    fun savedRecords_areListedNewestFirstAndTrimmed() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY.copy(artist = " ${NIGHT_FERRY.artist} "))
        repository.save(GLASS_HARBOUR)
        assertEquals(listOf(GLASS_HARBOUR, NIGHT_FERRY), repository.records.first().map { it.record })
    }

    @Test
    fun savingTheSameRecordTwice_keepsOne() = runTest(testDispatcher) {
        repository.save(NIGHT_FERRY)
        repository.save(NIGHT_FERRY.copy(album = NIGHT_FERRY.album.uppercase()))
        assertEquals(listOf(NIGHT_FERRY), repository.records.first().map { it.record })
    }

    private companion object {
        const val COVER_FOLDER = "covers"
        const val COVER_WIDTH = 40
        const val COVER_HEIGHT = 30
        val NIGHT_FERRY = RecognizedRecord(artist = "The Paper Lanterns", album = "Night Ferry", kind = RecordKind.Lp)
        val GLASS_HARBOUR = RecognizedRecord(artist = "Velvet Antenna", album = "Glass Harbour", kind = RecordKind.Single)
    }
}
