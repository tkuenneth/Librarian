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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.COMPACT_MARGIN
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE
import dev.tkuenneth.librarian.testsupport.DENSE_SCREEN
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import dev.tkuenneth.librarian.testsupport.TALL_COMPACT_WINDOW
import dev.tkuenneth.librarian.testsupport.TALL_EXPANDED_WINDOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = TALL_COMPACT_WINDOW)
class LibraryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val empty = context.getString(R.string.library_empty)

    private val twoRecords = listOf(StoredRecord(2, GLASS_HARBOUR), StoredRecord(1, NIGHT_FERRY))
    private val threeOfOneBand = listOf("Night Ferry", "Salt and Copper", "Windowsill").mapIndexed { index, album ->
        StoredRecord(index + 1L, NIGHT_FERRY.copy(album = album))
    }
    private val manyOfOneBand = (1L..MANY).map { StoredRecord(it, NIGHT_FERRY.copy(album = "Album $it")) }
    private val systemBar by lazy { with(composeTestRule.density) { SYSTEM_BAR.toDp() } }
    private val toggled = mutableListOf<Long>()
    private var revealed = 0

    private fun show(records: List<StoredRecord>, selectedIds: Set<Long> = emptySet(), revealId: Long? = null) {
        composeTestRule.setContent { Library(records, selectedIds, revealId) }
    }

    @Composable
    private fun Library(records: List<StoredRecord>, selectedIds: Set<Long> = emptySet(), revealId: Long? = null) {
        LibrarianTheme {
            LibraryScreen(
                bands = records.byBand(),
                selectedIds = selectedIds,
                revealId = revealId,
                onToggleSelection = { toggled += it },
                onRevealed = { revealed++ },
            )
        }
    }

    private fun showWithSystemBars(content: @Composable () -> Unit) {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(SYSTEM_BAR, 0, 0, SYSTEM_BAR))
            .build()
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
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
        val many = (1L..MANY).map { StoredRecord(it, RecognizedRecord("Artist $it", "Album $it", RecordKind.Lp)) }
        val last = many.byBand().last().records.single()
        show(many, selectedIds = setOf(last.id), revealId = last.id)
        composeTestRule.onNodeWithText(last.record.album).assertIsDisplayed()
        composeTestRule.onNodeWithText(last.record.artist).assertIsDisplayed()
        assertEquals(1, revealed)
    }

    @Test
    fun withoutRecords_theLibrarySaysSo() {
        show(emptyList())
        composeTestRule.onNodeWithText(empty).assertIsDisplayed()
    }

    @Test
    fun records_areShownWithAlbumAndKindBelowTheirBand() {
        show(twoRecords)
        listOf(GLASS_HARBOUR, NIGHT_FERRY).forEach { record ->
            composeTestRule.onNodeWithText(record.album).assertIsDisplayed()
            composeTestRule.onNode(hasText(record.artist) and isHeading()).assertIsDisplayed()
            composeTestRule.onNodeWithText(context.getString(record.kind.label)).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText(empty).assertDoesNotExist()
    }

    @Test
    fun onAnUprightPhone_twoAlbumsFitSideBySideAndTheThirdWraps() {
        show(threeOfOneBand)
        val (first, second, third) = threeOfOneBand.map { tileBounds(it.record.album) }
        assertEquals(COMPACT_MARGIN, first.left)
        assertEquals(first.top, second.top)
        assertTrue(second.left > first.right)
        assertEquals(first.left, third.left)
        assertTrue(third.top > first.bottom)
    }

    @Test
    @Config(qualifiers = TALL_EXPANDED_WINDOW)
    fun inAWiderWindow_moreAlbumsFitSideBySide() {
        show(threeOfOneBand)
        assertEquals(1, threeOfOneBand.map { tileBounds(it.record.album).top }.distinct().size)
    }

    @Test
    fun theNextBand_startsBelowTheCoversWithAGapTwiceThatBetweenThem() {
        show(threeOfOneBand + StoredRecord(4, GLASS_HARBOUR))
        val (first, second, third) = threeOfOneBand.map { tileBounds(it.record.album) }
        val nextBand = composeTestRule.onNodeWithText(GLASS_HARBOUR.artist).getUnclippedBoundsInRoot()
        assertEquals(first.left, nextBand.left)
        assertEquals(((second.left - first.right) * 2).value, (nextBand.top - third.bottom).value, ROUNDING)
    }

    @Test
    fun inACompactWindow_coversAreSmall() = assertCoverSize(COMPACT_COVER_SIZE)

    @Test
    @Config(qualifiers = NARROWEST_MEDIUM_WINDOW)
    fun fromAMediumWindowUp_coversAreLarger() = assertCoverSize(MEDIUM_COVER_SIZE)

    @Test
    @Config(qualifiers = TALL_EXPANDED_WINDOW + DENSE_SCREEN)
    fun onADenseScreen_aCoverIsNotDrawnLargerThanItWasSaved() =
        assertCoverSize(with(composeTestRule.density) { THUMBNAIL_SIDE.toDp() })

    private fun assertCoverSize(expected: Dp) {
        show(listOf(StoredRecord(1, NIGHT_FERRY)))
        val cover = composeTestRule.onNodeWithTag(LIBRARY_COVER_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(expected.value, cover.width.value, ROUNDING)
        assertEquals(expected.value, cover.height.value, ROUNDING)
    }

    @Test
    fun aRecordFarDownInItsBand_isScrolledIntoView() {
        val last = manyOfOneBand.byBand().single().records.last()
        show(manyOfOneBand, selectedIds = setOf(last.id), revealId = last.id)
        composeTestRule.onNodeWithText(last.record.album).assertIsDisplayed()
        assertEquals(1, revealed)
    }

    @Test
    fun aSystemBarAtTheSide_pushesTheCoversInwards() {
        showWithSystemBars { Library(twoRecords) }
        assertEquals(systemBar + COMPACT_MARGIN, tileBounds(NIGHT_FERRY.album).left)
    }

    @Test
    fun aSystemBarTheNavigationRailAlreadyCovers_isNotCountedAgain() {
        showWithSystemBars {
            Box(Modifier.consumeWindowInsets(WindowInsets(left = SYSTEM_BAR))) { Library(twoRecords) }
        }
        assertEquals(COMPACT_MARGIN, tileBounds(NIGHT_FERRY.album).left)
    }

    @Test
    fun aRevealedRecord_isNotBehindTheSystemBarAtTheBottom() {
        val last = manyOfOneBand.byBand().single().records.last()
        showWithSystemBars { Library(manyOfOneBand, revealId = last.id) }
        val list = composeTestRule.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        assertTrue(tileBounds(last.record.album).bottom <= list.bottom - systemBar)
    }

    private fun tileBounds(album: String) = composeTestRule.onNodeWithText(album).getUnclippedBoundsInRoot()

    private companion object {
        const val MANY = 60L
        const val NARROWEST_MEDIUM_WINDOW = "w600dp-h1200dp"
        const val ROUNDING = 1f
        const val SYSTEM_BAR = 48
    }
}
