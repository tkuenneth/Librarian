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

package dev.tkuenneth.librarian.backup

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class BackupFilesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var covers: File
    private lateinit var database: File
    private lateinit var oldest: File
    private lateinit var middle: File
    private lateinit var newest: File

    @Before
    fun createFiles() {
        covers = folder.newFolder("covers")
        database = file(folder.root, "librarian.db", 0)
        oldest = file(covers, "oldest.jpg", 1)
        newest = file(covers, "newest.jpg", 3)
        middle = file(covers, "middle.jpg", 2)
    }

    private fun file(parent: File, name: String, minute: Long) = File(parent, name).apply {
        writeBytes(ByteArray(SIZE))
        setLastModified(minute * MINUTE_MILLIS)
    }

    private fun within(quota: Long) = filesWithin(quota, listOf(oldest, database, newest, middle), covers)

    @Test
    fun withEnoughRoom_everythingIsBackedUp() {
        assertEquals(listOf(database, newest, middle, oldest), within(4 * STORED_SIZE))
    }

    @Test
    fun withTooLittleRoom_theOldestCoversAreLeftOut() {
        assertEquals(listOf(database, newest, middle), within(4 * STORED_SIZE - 1))
        assertEquals(listOf(database, newest), within(2 * STORED_SIZE))
    }

    @Test
    fun withoutRoomForAnyCover_theDatabaseIsStillBackedUp() {
        assertEquals(listOf(database), within(2 * STORED_SIZE - 1))
    }

    private companion object {
        const val SIZE = 1_000
        const val STORED_SIZE = SIZE + ARCHIVE_OVERHEAD
        const val MINUTE_MILLIS = 60_000L
    }
}
