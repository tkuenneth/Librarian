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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.COMPACT_MARGIN
import dev.tkuenneth.librarian.MEDIUM_MARGIN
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
import dev.tkuenneth.librarian.translucentSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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

    private val clearSelection = context.getString(R.string.clear_selection)
    private val edit = context.getString(R.string.edit)
    private val delete = context.getString(R.string.delete)

    private val about = context.getString(R.string.about)

    private val twoRecords = listOf(StoredRecord(2, GLASS_HARBOUR), StoredRecord(1, NIGHT_FERRY))
    private val threeOfOneBand = listOf("Night Ferry", "Salt and Copper", SECOND_ALBUM).mapIndexed { index, album ->
        StoredRecord(index + 1L, NIGHT_FERRY.copy(album = album))
    }
    private val manyOfOneBand = (1L..MANY).map { StoredRecord(it, NIGHT_FERRY.copy(album = "Album $it")) }
    private val systemBar by lazy { with(composeTestRule.density) { SYSTEM_BAR.toDp() } }
    private val shownCovers = mutableListOf<StoredRecord>()
    private val toggled = mutableListOf<Long>()
    private val longPressed = mutableListOf<Long>()
    private var revealed = 0
    private var cleared = 0
    private var editRequested = 0
    private var deleteRequested = 0
    private var deleteConfirmed = 0
    private var deleteDismissed = 0

    private fun show(records: List<StoredRecord>?, selectedIds: Set<Long> = emptySet(), revealId: Long? = null, deleteDialogVisible: Boolean = false) {
        composeTestRule.setContent { Library(records, selectedIds, revealId, deleteDialogVisible) }
    }

    @Composable
    private fun Library(records: List<StoredRecord>?, selectedIds: Set<Long> = emptySet(), revealId: Long? = null, deleteDialogVisible: Boolean = false) {
        LibrarianTheme {
            LibraryScreen(
                bands = records?.byBand(),
                selectedIds = selectedIds,
                revealId = revealId,
                edit = null,
                deleteDialogVisible = deleteDialogVisible,
                shownCover = null,
                onShowCover = { shownCovers += it },
                onHideCover = {},
                onToggleSelection = { toggled += it },
                onSelect = { longPressed += it },
                onClearSelection = { cleared++ },
                onEdit = { editRequested++ },
                onSaveEdit = {},
                onDismissEdit = {},
                onDelete = { deleteRequested++ },
                onConfirmDelete = { deleteConfirmed++ },
                onDismissDelete = { deleteDismissed++ },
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
    fun aLongPress_selectsTheRecord() {
        show(twoRecords)
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performTouchInput { longClick() }
        assertEquals(listOf(1L), longPressed)
        assertTrue(toggled.isEmpty())
    }

    @Test
    fun whileARecordIsSelected_aLongPressStillSelectsAndNeverToggles() {
        show(twoRecords, selectedIds = setOf(2L))
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performTouchInput { longClick() }
        composeTestRule.onNodeWithText(GLASS_HARBOUR.album).performTouchInput { longClick() }
        assertEquals(listOf(1L, 2L), longPressed)
        assertTrue(toggled.isEmpty())
    }

    @Test
    fun withoutASelection_aTapShowsTheCoverAndSelectsNothing() {
        show(twoRecords)
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performClick()
        assertEquals(listOf(NIGHT_FERRY), shownCovers.map { it.record })
        assertTrue(toggled.isEmpty())
    }

    @Test
    fun whileARecordIsSelected_aTapSelectsOrDeselects() {
        show(twoRecords, selectedIds = setOf(2L))
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performClick()
        composeTestRule.onNodeWithText(GLASS_HARBOUR.album).performClick()
        assertEquals(listOf(1L, 2L), toggled)
        assertTrue(shownCovers.isEmpty())
    }

    @Test
    fun aSelectedRecord_isMarkedAsSelected() {
        show(twoRecords, selectedIds = setOf(2L))
        composeTestRule.onNode(hasText(GLASS_HARBOUR.album) and isSelected()).assertIsDisplayed()
        composeTestRule.onNode(hasText(NIGHT_FERRY.album) and isSelected()).assertDoesNotExist()
    }

    @Test
    fun aSelection_isCountedAndCanBeCleared() {
        show(twoRecords, selectedIds = setOf(1L, 2L))
        composeTestRule.onNodeWithText(context.resources.getQuantityString(R.plurals.selected_count, 2, 2)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(clearSelection).performClick()
        assertEquals(1, cleared)
    }

    @Test
    fun withoutASelection_thereIsNothingToClear() {
        show(twoRecords)
        composeTestRule.onNodeWithContentDescription(clearSelection).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(delete).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(edit).assertDoesNotExist()
        composeTestRule.onNodeWithText(context.resources.getQuantityString(R.plurals.selected_count, 0, 0)).assertDoesNotExist()
    }

    @Test
    fun theInfoAction_opensTheAboutSheet() {
        show(twoRecords)
        composeTestRule.onNodeWithText(context.getString(R.string.license_note)).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(about).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.license_note)).assertIsDisplayed()
    }

    @Test
    fun anEmptyLibrary_hasTheInfoActionToo() {
        show(emptyList())
        composeTestRule.onNodeWithContentDescription(about).assertIsDisplayed()
    }

    @Test
    fun duringASelection_theInfoActionMakesRoomForTheActionsOfTheSelection() {
        show(twoRecords, selectedIds = setOf(1L))
        composeTestRule.onNodeWithContentDescription(about).assertDoesNotExist()
    }

    @Test
    fun oneSelectedRecord_canBeEdited() {
        show(twoRecords, selectedIds = setOf(1L))
        composeTestRule.onNodeWithContentDescription(edit).performClick()
        assertEquals(1, editRequested)
    }

    @Test
    fun severalSelectedRecords_canOnlyBeDeleted() {
        show(twoRecords, selectedIds = setOf(1L, 2L))
        composeTestRule.onNodeWithContentDescription(edit).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(delete).assertIsDisplayed()
    }

    @Test
    fun theDeleteAction_asksForTheDeletion() {
        show(twoRecords, selectedIds = setOf(1L))
        composeTestRule.onNodeWithContentDescription(delete).performClick()
        assertEquals(1, deleteRequested)
        assertEquals(0, deleteConfirmed)
    }

    @Test
    fun theDeleteDialog_namesTheNumberAndDeletesOrCancels() {
        show(twoRecords, selectedIds = setOf(1L, 2L), deleteDialogVisible = true)
        composeTestRule.onNodeWithText(context.resources.getQuantityString(R.plurals.delete_records_title, 2, 2)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.cancel)).performClick()
        assertEquals(1, deleteDismissed)
        assertEquals(0, deleteConfirmed)
        composeTestRule.onNodeWithText(delete).performClick()
        assertEquals(1, deleteConfirmed)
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
    fun records_areShownWithTheirAlbumBelowTheirBand() {
        show(twoRecords)
        listOf(GLASS_HARBOUR, NIGHT_FERRY).forEach { record ->
            composeTestRule.onNodeWithText(record.album).assertIsDisplayed()
            composeTestRule.onNode(hasText(record.artist) and isHeading()).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText(empty).assertDoesNotExist()
    }

    @Test
    fun onlyASingle_hasTheBadge() {
        show(twoRecords)
        val single = hasText(context.getString(R.string.single))
        composeTestRule.onNode(hasText(GLASS_HARBOUR.album) and single).assertIsDisplayed()
        composeTestRule.onNode(hasText(NIGHT_FERRY.album) and single).assertDoesNotExist()
    }

    @Test
    fun onAnUprightPhone_twoAlbumsFitSideBySideAndTheThirdWraps() {
        show(threeOfOneBand)
        val (first, second, third) = threeOfOneBand.map { tileBounds(it.record.album) }
        assertEquals(COMPACT_MARGIN, first.left)
        assertEquals(first.top, second.top)
        assertTrue(second.left > first.right)
        assertEquals(first.left, third.left)
        assertEquals(first.width.value, third.width.value, ROUNDING)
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
    fun inACompactWindow_twoSquareCoversFillTheRow() = assertFullRow(covers = 2, margin = COMPACT_MARGIN)

    @Test
    @Config(qualifiers = NARROWEST_MEDIUM_WINDOW)
    fun fromAMediumWindowUp_coversAreLarger() = assertFullRow(covers = 2, margin = MEDIUM_MARGIN)

    @Test
    @Config(qualifiers = TALL_EXPANDED_WINDOW + DENSE_SCREEN)
    fun onADenseScreen_anotherCoverJoinsTheRowInsteadOfDrawingThemLargerThanSaved() =
        assertFullRow(covers = 5, margin = MEDIUM_MARGIN)

    private fun assertFullRow(covers: Int, margin: Dp) {
        show(manyOfOneBand)
        val tiles = manyOfOneBand.map { tileBounds(it.record.album) }
        val row = tiles.filter { it.top == tiles.first().top }
        assertEquals(covers, row.size)
        val window = composeTestRule.onRoot().getUnclippedBoundsInRoot()
        assertEquals(margin.value, row.first().left.value, ROUNDING)
        val onePixel = with(composeTestRule.density) { 1.toDp().value }
        assertEquals(margin.value, (window.right - row.last().right).value, onePixel / 2)
        val cover = composeTestRule.onAllNodesWithTag(LIBRARY_COVER_TAG, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot()
        assertEquals(row.first().width.value, cover.width.value, ROUNDING)
        assertEquals(cover.width.value, cover.height.value, ROUNDING)
        assertTrue(with(composeTestRule.density) { cover.width.roundToPx() } <= THUMBNAIL_SIDE)
    }

    @Test
    fun theAlbum_isWrittenAcrossTheTopOfItsCover() {
        show(listOf(StoredRecord(1, GLASS_HARBOUR)))
        val cover = composeTestRule.onNodeWithTag(LIBRARY_COVER_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val album = composeTestRule.onNodeWithText(GLASS_HARBOUR.album, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals((cover.left + TITLE_HORIZONTAL_PADDING).value, album.left.value, ROUNDING)
        assertEquals((cover.top + TITLE_VERTICAL_PADDING).value, album.top.value, ROUNDING)
        assertEquals((cover.right - TITLE_HORIZONTAL_PADDING).value, album.right.value, ROUNDING)
        assertEquals(cover.bottom, tileBounds(GLASS_HARBOUR.album).bottom)
    }

    @Test
    fun inTheLightTheme_theAlbumIsReadableOnAnyCover() = assertTheAlbumIsReadableOnAnyCover()

    @Test
    @Config(qualifiers = "+night")
    fun inTheDarkTheme_theAlbumIsReadableOnAnyCover() = assertTheAlbumIsReadableOnAnyCover()

    private fun assertTheAlbumIsReadableOnAnyCover() {
        lateinit var colors: ColorScheme
        composeTestRule.setContent { LibrarianTheme { colors = MaterialTheme.colorScheme } }
        composeTestRule.waitForIdle()
        for (cover in listOf(Color.Black, Color.White)) {
            val behindTheAlbum = colors.translucentSurface.compositeOver(cover).toArgb()
            val contrast = ColorUtils.calculateContrast(colors.onSurface.toArgb(), behindTheAlbum)
            assertTrue("$contrast on $cover", contrast >= READABLE_CONTRAST)
        }
    }

    @Test
    fun aSingle_isAsLargeAsAnLp() {
        show(listOf(StoredRecord(1, NIGHT_FERRY), StoredRecord(2, NIGHT_FERRY.copy(album = SECOND_ALBUM, kind = RecordKind.Single))))
        val lp = tileBounds(NIGHT_FERRY.album)
        val single = tileBounds(SECOND_ALBUM)
        assertEquals(lp.top, single.top)
        assertEquals(lp.width.value, single.width.value, ROUNDING)
        assertEquals(lp.height.value, single.height.value, ROUNDING)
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

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun theFirstBand_startsBelowTheAppBarAndScrollsUnderneathIt() {
        show(manyOfOneBand)
        val band = composeTestRule.onNodeWithText(NIGHT_FERRY.artist)
        assertEquals(TopAppBarDefaults.TopAppBarExpandedHeight, band.getUnclippedBoundsInRoot().top)
        composeTestRule.onNode(hasScrollAction()).performTouchInput { swipeUp(endY = centerY) }
        assertTrue(composeTestRule.onAllNodesWithTag(LIBRARY_COVER_TAG, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot().top < 0.dp)
    }

    private fun <T> midwayAfter(change: () -> Unit, read: () -> T): T {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread(change)
        repeat(FRAMES_TO_MIDWAY) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }
        val value = read()
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        return value
    }

    @Test
    fun beforeTheRecordsHaveArrived_theLibraryDoesNotSayItIsEmpty() {
        show(records = null)
        composeTestRule.onNodeWithText(empty).assertDoesNotExist()
    }

    @Test
    fun afterADeletion_theNextCoverGlidesIntoTheGap() {
        var records by mutableStateOf(threeOfOneBand)
        composeTestRule.setContent { Library(records) }
        val (first, second) = threeOfOneBand.map { it.record.album }
        val gap = tileBounds(first).left
        val start = tileBounds(second).left
        val between = midwayAfter({ records = records.drop(1) }) { tileBounds(second).left }
        assertTrue("$between is not between $gap and $start", between > gap && between < start)
        assertEquals(gap, tileBounds(second).left)
    }

    @Test
    fun whenABandDisappears_theNextOneGlidesUp() {
        var records by mutableStateOf(twoRecords)
        composeTestRule.setContent { Library(records) }
        val (upper, lower) = twoRecords.byBand().map { it.band }
        val top = tileBounds(upper).top
        val start = tileBounds(lower).top
        val between = midwayAfter({ records = records.filter { it.record.artist == lower } }) { tileBounds(lower).top }
        assertTrue("$between is not between $top and $start", between > top && between < start)
        assertEquals(top, tileBounds(lower).top)
    }

    @Test
    fun afterTheLastDeletion_theLibraryFadesToItsEmptyText() {
        var records by mutableStateOf(threeOfOneBand)
        composeTestRule.setContent { Library(records) }
        midwayAfter({ records = emptyList() }) {
            composeTestRule.onNodeWithText(NIGHT_FERRY.artist).assertExists()
            composeTestRule.onNodeWithText(empty).assertExists()
        }
        composeTestRule.onNodeWithText(NIGHT_FERRY.artist).assertDoesNotExist()
        composeTestRule.onNodeWithText(empty).assertIsDisplayed()
    }

    @Test
    fun aSelection_slidesItsActionsIntoTheAppBar() {
        var selectedIds by mutableStateOf(emptySet<Long>())
        composeTestRule.setContent { Library(twoRecords, selectedIds) }
        val clear = composeTestRule.onNodeWithContentDescription(clearSelection)
        val between = midwayAfter({ selectedIds = setOf(1L) }) { clear.getUnclippedBoundsInRoot().left }
        assertNotEquals(clear.getUnclippedBoundsInRoot().left, between)
    }

    @Test
    fun theActionsOfAClearedSelection_cannotBeTappedWhileTheyFadeOut() {
        var selectedIds by mutableStateOf(setOf(1L))
        composeTestRule.setContent { Library(twoRecords, selectedIds) }
        midwayAfter({ selectedIds = emptySet() }) {
            for (action in listOf(clearSelection, edit, delete)) {
                composeTestRule.onNodeWithContentDescription(action).assertDoesNotExist()
            }
        }
    }

    private fun tileBounds(album: String) = composeTestRule.onNodeWithText(album).getUnclippedBoundsInRoot()

    private companion object {
        const val MANY = 60L
        const val FRAMES_TO_MIDWAY = 5
        const val NARROWEST_MEDIUM_WINDOW = "w600dp-h1200dp"
        const val READABLE_CONTRAST = 4.5
        const val ROUNDING = 1f
        const val SECOND_ALBUM = "Windowsill"
        const val SYSTEM_BAR = 48
    }
}
