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

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LibraryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val empty = context.getString(R.string.library_empty)

    @Test
    fun withoutRecords_theLibrarySaysSo() {
        composeTestRule.setContent { LibrarianTheme { LibraryScreen(emptyList()) } }
        composeTestRule.onNodeWithText(empty).assertIsDisplayed()
    }

    @Test
    fun records_areListedWithAlbumArtistAndKind() {
        composeTestRule.setContent {
            LibrarianTheme { LibraryScreen(listOf(StoredRecord(2, GLASS_HARBOUR), StoredRecord(1, NIGHT_FERRY))) }
        }
        listOf(GLASS_HARBOUR, NIGHT_FERRY).forEach { record ->
            composeTestRule.onNodeWithText(record.album).assertIsDisplayed()
            composeTestRule.onNodeWithText(record.artist).assertIsDisplayed()
            composeTestRule.onNodeWithText(context.getString(record.kind.label)).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText(empty).assertDoesNotExist()
    }

    @Test
    fun aRecordWithACover_showsItAndOneWithoutShowsNone() {
        composeTestRule.setContent {
            LibrarianTheme {
                LibraryScreen(listOf(StoredRecord(2, GLASS_HARBOUR, File(context.filesDir, COVER)), StoredRecord(1, NIGHT_FERRY)))
            }
        }
        composeTestRule.onAllNodesWithTag(LIBRARY_COVER_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    private companion object {
        const val COVER = "cover.jpg"
    }
}
