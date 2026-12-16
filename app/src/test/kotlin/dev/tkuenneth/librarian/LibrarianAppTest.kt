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

package dev.tkuenneth.librarian

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dev.tkuenneth.librarian.data.RecordRepository
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.testsupport.FakeScanCamera
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import dev.tkuenneth.librarian.testsupport.PHONE_ON_ITS_SIDE_WINDOW
import dev.tkuenneth.librarian.testsupport.UPRIGHT_PHONE_WINDOW
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class LibrarianAppTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repository: RecordRepository

    @Inject
    lateinit var camera: FakeScanCamera

    @Before
    fun inject() = hiltRule.inject()

    private val scan get() = composeTestRule.activity.getString(R.string.scan)
    private val library get() = composeTestRule.activity.getString(R.string.library)
    private val allowCamera get() = composeTestRule.activity.getString(R.string.allow_camera)
    private val libraryEmpty get() = composeTestRule.activity.getString(R.string.library_empty)

    @Test
    fun theNavigationBar_getsNoSystemScrim() {
        assertFalse(composeTestRule.activity.window.isNavigationBarContrastEnforced)
    }

    @Test
    @Config(qualifiers = UPRIGHT_PHONE_WINDOW)
    fun onAnUprightPhone_theDestinationsSitSideBySide() {
        val scanBounds = composeTestRule.onNodeWithText(scan).getUnclippedBoundsInRoot()
        val libraryBounds = composeTestRule.onNodeWithText(library).getUnclippedBoundsInRoot()
        assertTrue(libraryBounds.left >= scanBounds.right)
    }

    @Test
    @Config(qualifiers = PHONE_ON_ITS_SIDE_WINDOW)
    fun onAPhoneOnItsSide_theDestinationsAreStackedInARail() {
        val scanBounds = composeTestRule.onNodeWithText(scan).getUnclippedBoundsInRoot()
        val libraryBounds = composeTestRule.onNodeWithText(library).getUnclippedBoundsInRoot()
        assertTrue(libraryBounds.top >= scanBounds.bottom)
    }

    @Test
    fun aSelectionInTheLibrary_survivesARecreationAndEndsWhenTheLibraryIsLeft() {
        runBlocking { repository.save(NIGHT_FERRY) }
        composeTestRule.onNodeWithText(library).performClick()
        longPress(NIGHT_FERRY)
        assertSelected(NIGHT_FERRY)
        composeTestRule.activityRule.scenario.recreate()
        assertSelected(NIGHT_FERRY)
        composeTestRule.onNodeWithText(scan).performClick()
        composeTestRule.onNodeWithText(library).performClick()
        assertNotSelected(NIGHT_FERRY)
    }

    private fun selectInTheLibrary(record: RecognizedRecord) {
        runBlocking { repository.save(record) }
        composeTestRule.onNodeWithText(library).performClick()
        longPress(record)
    }

    private fun longPress(record: RecognizedRecord) =
        composeTestRule.onNodeWithText(record.album).performTouchInput { longClick() }

    private fun assertSelected(record: RecognizedRecord) =
        composeTestRule.onNode(hasText(record.album) and isSelected()).assertIsDisplayed()

    private fun assertNotSelected(record: RecognizedRecord) {
        composeTestRule.onNodeWithText(record.album).assertIsDisplayed()
        composeTestRule.onNode(hasText(record.album) and isSelected()).assertDoesNotExist()
    }

    private fun action(label: Int) =
        composeTestRule.onNodeWithContentDescription(composeTestRule.activity.getString(label))

    private fun pressBack() =
        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun button(label: Int) = composeTestRule.onNodeWithText(composeTestRule.activity.getString(label))

    @Test
    @Config(qualifiers = UPRIGHT_PHONE_WINDOW)
    fun aSelectedRecord_canBeEdited() {
        selectInTheLibrary(NIGHT_FERRY)
        action(R.string.edit).performClick()
        button(R.string.cancel).performClick()
        button(R.string.edit_record).assertDoesNotExist()
        assertSelected(NIGHT_FERRY)
        action(R.string.edit).performClick()
        composeTestRule.onNode(hasSetTextAction() and hasText(NIGHT_FERRY.artist)).performTextReplacement(NEW_BAND)
        button(R.string.save).performClick()
        button(R.string.edit_record).assertDoesNotExist()
        composeTestRule.onNodeWithText(NEW_BAND).assertIsDisplayed()
        composeTestRule.onNodeWithText(NIGHT_FERRY.artist).assertDoesNotExist()
        assertNotSelected(NIGHT_FERRY)
    }

    @Test
    @Config(qualifiers = UPRIGHT_PHONE_WINDOW)
    fun duringASelection_aLongPressOnlyAddsWhileATapAlsoRemoves() {
        runBlocking { repository.save(GLASS_HARBOUR) }
        selectInTheLibrary(NIGHT_FERRY)
        longPress(GLASS_HARBOUR)
        longPress(GLASS_HARBOUR)
        assertSelected(NIGHT_FERRY)
        assertSelected(GLASS_HARBOUR)
        composeTestRule.onNodeWithText(GLASS_HARBOUR.album).performClick()
        assertSelected(NIGHT_FERRY)
        assertNotSelected(GLASS_HARBOUR)
    }

    @Test
    fun aTappedCover_survivesARecreationAndAnotherTapClosesIt() {
        runBlocking { repository.save(NIGHT_FERRY) }
        composeTestRule.onNodeWithText(library).performClick()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).performClick()
        action(R.string.close_cover).assertIsDisplayed()
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.onNodeWithContentDescription(NIGHT_FERRY.album).assertIsDisplayed()

        action(R.string.close_cover).performClick()

        action(R.string.close_cover).assertDoesNotExist()
        assertNotSelected(NIGHT_FERRY)
    }

    @Test
    fun aSelectedRecord_canBeDeletedAfterAConfirmation() {
        selectInTheLibrary(NIGHT_FERRY)
        action(R.string.delete).performClick()
        button(R.string.cancel).performClick()
        button(R.string.cancel).assertDoesNotExist()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertIsDisplayed()
        action(R.string.delete).performClick()
        button(R.string.delete).performClick()
        composeTestRule.onNodeWithText(libraryEmpty).assertIsDisplayed()
    }

    @Test
    fun aSelection_canBeCleared() {
        selectInTheLibrary(NIGHT_FERRY)
        action(R.string.clear_selection).performClick()
        assertNotSelected(NIGHT_FERRY)
        action(R.string.clear_selection).assertDoesNotExist()
    }

    @Test
    fun backDuringASelection_clearsItBeforeItLeavesTheLibrary() {
        selectInTheLibrary(NIGHT_FERRY)
        composeTestRule.activityRule.scenario.recreate()
        assertSelected(NIGHT_FERRY)

        pressBack()

        composeTestRule.onNodeWithText(library).assertIsSelected()
        assertNotSelected(NIGHT_FERRY)

        pressBack()

        composeTestRule.onNodeWithText(scan).assertIsSelected()
    }

    @Test
    fun theAppStartsOnScan() {
        composeTestRule.onNodeWithText(scan).assertIsSelected()
        composeTestRule.onNodeWithText(library).assertIsNotSelected()
        composeTestRule.onNodeWithText(allowCamera).assertIsDisplayed()
    }

    @Test
    fun choosingLibrary_showsTheLibrary() {
        composeTestRule.onNodeWithText(library).performClick()

        composeTestRule.onNodeWithText(library).assertIsSelected()
        composeTestRule.onNodeWithText(libraryEmpty).assertIsDisplayed()
        composeTestRule.onNodeWithText(allowCamera).assertDoesNotExist()
    }

    @Test
    fun theCamera_runsOnlyWhileScanIsShown() {
        shadowOf(composeTestRule.activity.application).grantPermissions(Manifest.permission.CAMERA)
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.onNodeWithText(scan).assertIsSelected()
        assertTrue(camera.isShown)

        composeTestRule.onNodeWithText(library).performClick()
        composeTestRule.onNodeWithText(libraryEmpty).assertIsDisplayed()
        composeTestRule.waitForIdle()
        assertFalse(camera.isShown)

        composeTestRule.onNodeWithText(scan).performClick()
        composeTestRule.waitForIdle()
        assertTrue(camera.isShown)
    }

    @Test
    fun theChosenDestination_survivesARecreation() {
        composeTestRule.onNodeWithText(library).performClick()

        composeTestRule.activityRule.scenario.recreate()

        composeTestRule.onNodeWithText(library).assertIsSelected()
        composeTestRule.onNodeWithText(libraryEmpty).assertIsDisplayed()
    }

    @Test
    fun theAboutSheetAndTheLicences_surviveARecreation() {
        composeTestRule.onNodeWithText(library).performClick()
        action(R.string.about).performClick()
        button(R.string.open_source_licenses).performScrollTo().performClick()
        composeTestRule.waitUntilAtLeastOneExists(hasText(A_LISTED_LIBRARY), LIBRARIES_TIMEOUT_MILLIS)

        composeTestRule.activityRule.scenario.recreate()

        button(R.string.license_note).assertExists()
        composeTestRule.waitUntilAtLeastOneExists(hasText(A_LISTED_LIBRARY), LIBRARIES_TIMEOUT_MILLIS)
    }

    @Test
    fun backOnLibrary_returnsToScan() {
        composeTestRule.onNodeWithText(library).performClick()
        composeTestRule.onNodeWithText(libraryEmpty).assertIsDisplayed()

        pressBack()

        composeTestRule.onNodeWithText(scan).assertIsSelected()
        composeTestRule.onNodeWithText(allowCamera).assertIsDisplayed()
    }

    private companion object {
        const val NEW_BAND = "The Tin Lanterns"
        const val A_LISTED_LIBRARY = "AboutLibraries Core Library"
        const val LIBRARIES_TIMEOUT_MILLIS = 10_000L
    }
}
