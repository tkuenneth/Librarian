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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LibraryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val empty = context.getString(R.string.library_empty)

    private val twoRecords = listOf(StoredRecord(2, GLASS_HARBOUR), StoredRecord(1, NIGHT_FERRY))
    private val toggled = mutableListOf<Long>()
    private var revealed = 0

    private fun show(records: List<StoredRecord>, selectedIds: Set<Long> = emptySet(), revealId: Long? = null) {
        composeTestRule.setContent {
            LibrarianTheme {
                LibraryScreen(
                    records = records,
                    selectedIds = selectedIds,
                    revealId = revealId,
                    onToggleSelection = { toggled += it },
                    onRevealed = { revealed++ },
                )
            }
        }
    }

    @Test
    fun aLongPress_selectsARecord() {
        show(twoRecords)
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performTouchInput { longClick() }
        assertEquals(listOf(1L), toggled)
    }

    @Test
    fun withoutASelection_aTapSelectsNothing() {
        show(twoRecords)
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performClick()
        assertTrue(toggled.isEmpty())
    }

    @Test
    fun whileARecordIsSelected_aTapSelectsOrDeselects() {
        show(twoRecords, selectedIds = setOf(2L))
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performClick()
        composeTestRule.onNodeWithText(GLASS_HARBOUR.album).performClick()
        assertEquals(listOf(1L, 2L), toggled)
    }

    @Test
    fun aSelectedRecord_isMarkedAsSelected() {
        show(twoRecords, selectedIds = setOf(2L))
        composeTestRule.onNode(hasText(GLASS_HARBOUR.album) and isSelected()).assertIsDisplayed()
        composeTestRule.onNode(hasText(NIGHT_FERRY.album) and isSelected()).assertDoesNotExist()
    }

    @Test
    fun aRecordToReveal_isScrolledIntoViewOnce() {
        val many = (MANY downTo 1L).map { StoredRecord(it, RecognizedRecord("Artist $it", "Album $it", RecordKind.Lp)) }
        show(many, selectedIds = setOf(1L), revealId = 1L)
        composeTestRule.onNodeWithText("Album 1").assertIsDisplayed()
        assertEquals(1, revealed)
    }

    @Test
    fun withoutRecords_theLibrarySaysSo() {
        show(emptyList())
        composeTestRule.onNodeWithText(empty).assertIsDisplayed()
    }

    @Test
    fun records_areListedWithAlbumArtistAndKind() {
        show(twoRecords)
        listOf(GLASS_HARBOUR, NIGHT_FERRY).forEach { record ->
            composeTestRule.onNodeWithText(record.album).assertIsDisplayed()
            composeTestRule.onNodeWithText(record.artist).assertIsDisplayed()
            composeTestRule.onNodeWithText(context.getString(record.kind.label)).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText(empty).assertDoesNotExist()
    }

    @Test
    fun aRecordWithACover_showsItAndOneWithoutShowsNone() {
        show(listOf(StoredRecord(2, GLASS_HARBOUR, File(context.filesDir, COVER)), StoredRecord(1, NIGHT_FERRY)))
        composeTestRule.onAllNodesWithTag(LIBRARY_COVER_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    private companion object {
        const val COVER = "cover.jpg"
        const val MANY = 60L
    }
}
