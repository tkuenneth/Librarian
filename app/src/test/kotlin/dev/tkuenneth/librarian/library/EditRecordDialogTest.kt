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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.RecognizedRecord
import dev.tkuenneth.librarian.record.RecordKind
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import dev.tkuenneth.librarian.testsupport.PHONE_ON_ITS_SIDE_WINDOW
import dev.tkuenneth.librarian.testsupport.UPRIGHT_PHONE_WINDOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = UPRIGHT_PHONE_WINDOW)
class EditRecordDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val saved = mutableListOf<RecognizedRecord>()
    private var dismissed = 0
    private var edit by mutableStateOf(RecordEdit(StoredRecord(1, NIGHT_FERRY)))

    private val band get() = field(R.string.band_name)
    private val album get() = field(R.string.album_title)
    private val save get() = composeTestRule.onNodeWithText(context.getString(R.string.save))
    private val single get() = composeTestRule.onNode(hasText(context.getString(R.string.single)) and isToggleable())
    private val alreadyStored get() = text(R.string.already_stored)

    private fun text(id: Int) = composeTestRule.onNodeWithText(context.getString(id), useUnmergedTree = true)

    private fun field(label: Int) =
        composeTestRule.onNode(hasSetTextAction() and hasText(context.getString(label)))

    @Composable
    private fun Dialog() {
        LibrarianTheme { EditRecordDialog(edit, onSave = { saved += it }, onDismiss = { dismissed++ }) }
    }

    @Test
    fun theDialog_startsWithTheStoredNamesAndSavesTheEditedOnes() {
        composeTestRule.setContent { Dialog() }
        composeTestRule.onNodeWithText(NIGHT_FERRY.artist).assertIsDisplayed()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertIsDisplayed()
        band.performTextReplacement(NEW_BAND)
        album.performTextReplacement(NEW_ALBUM)
        save.performClick()
        assertEquals(listOf(NIGHT_FERRY.copy(artist = NEW_BAND, album = NEW_ALBUM)), saved)
    }

    @Test
    fun theCheckbox_turnsAnLpIntoASingleAndBack() {
        composeTestRule.setContent { Dialog() }
        single.assertIsOff()
        single.performClick()
        single.assertIsOn()
        save.performClick()
        single.performClick()
        save.performClick()
        assertEquals(listOf(NIGHT_FERRY.copy(kind = RecordKind.Single), NIGHT_FERRY), saved)
    }

    @Test
    fun theCheckbox_startsCheckedForASingle() {
        edit = RecordEdit(StoredRecord(1, GLASS_HARBOUR))
        composeTestRule.setContent { Dialog() }
        single.assertIsOn()
    }

    @Test
    fun cancel_savesNothing() {
        composeTestRule.setContent { Dialog() }
        band.performTextReplacement(NEW_BAND)
        composeTestRule.onNodeWithText(context.getString(R.string.cancel)).performClick()
        assertEquals(1, dismissed)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun withoutNames_nothingIsSavedAndBothFieldsSayWhy() {
        composeTestRule.setContent { Dialog() }
        band.performTextReplacement(BLANK)
        album.performTextReplacement(BLANK)
        text(R.string.band_name_missing).assertDoesNotExist()
        text(R.string.album_title_missing).assertDoesNotExist()
        save.performClick()
        text(R.string.band_name_missing).assertIsDisplayed()
        text(R.string.album_title_missing).assertIsDisplayed()
        assertTrue(saved.isEmpty())
        band.performTextReplacement(NEW_BAND)
        text(R.string.band_name_missing).assertDoesNotExist()
        album.performImeAction()
        assertTrue(saved.isEmpty())
        band.performTextReplacement(BLANK)
        album.performTextReplacement(NEW_ALBUM)
        save.performClick()
        assertTrue(saved.isEmpty())
        band.performTextReplacement(NEW_BAND)
        album.performImeAction()
        assertEquals(listOf(NIGHT_FERRY.copy(artist = NEW_BAND, album = NEW_ALBUM)), saved)
    }

    @Test
    @Config(qualifiers = PHONE_ON_ITS_SIDE_WINDOW)
    fun onAPhoneOnItsSide_itIsTheSameDialogAndScrollsAsAWhole() {
        composeTestRule.setContent { Dialog() }
        text(R.string.cancel).assertIsDisplayed()
        for (content in listOf(R.string.edit_record, R.string.band_name, R.string.album_title, R.string.single, R.string.save)) {
            composeTestRule.onNode(hasScrollAction() and hasAnyDescendant(hasText(context.getString(content)))).assertExists()
        }
    }

    @Test
    fun swapping_exchangesTheTwoFieldsAndSavesNothingByItself() {
        composeTestRule.setContent { Dialog() }
        val swap = composeTestRule.onNodeWithContentDescription(context.getString(R.string.swap_band_and_album))
        swap.performClick()
        field(R.string.band_name).assertTextContains(NIGHT_FERRY.album)
        field(R.string.album_title).assertTextContains(NIGHT_FERRY.artist)
        assertTrue(saved.isEmpty())
        save.performClick()
        assertEquals(listOf(NIGHT_FERRY.copy(artist = NIGHT_FERRY.album, album = NIGHT_FERRY.artist)), saved)
    }

    @Test
    fun theKeyboardActions_moveToTheAlbumAndThenSave() {
        composeTestRule.setContent { Dialog() }
        band.performImeAction()
        album.assertIsFocused()
        album.performImeAction()
        assertEquals(listOf(NIGHT_FERRY), saved)
    }

    @Test
    fun namesOfAnotherRecord_areReportedUntilTheyChange() {
        composeTestRule.setContent { Dialog() }
        alreadyStored.assertDoesNotExist()
        band.performTextReplacement(GLASS_HARBOUR.artist)
        album.performTextReplacement(GLASS_HARBOUR.album)
        save.performClick()
        edit = edit.copy(alreadyStored = saved.single())
        alreadyStored.assertIsDisplayed()
        album.performTextReplacement(NEW_ALBUM)
        alreadyStored.assertDoesNotExist()
    }

    @Test
    fun theEditedRecord_survivesARestoration() {
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent { Dialog() }
        band.performTextReplacement(NEW_BAND)
        album.performTextReplacement(NEW_ALBUM)
        single.performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        save.performClick()
        assertEquals(listOf(RecognizedRecord(NEW_BAND, NEW_ALBUM, RecordKind.Single)), saved)
    }

    @Test
    fun aMissingName_isStillReportedAfterARestoration() {
        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent { Dialog() }
        band.performTextReplacement(BLANK)
        save.performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        text(R.string.band_name_missing).assertIsDisplayed()
    }

    private companion object {
        const val NEW_BAND = "The Tin Lanterns"
        const val NEW_ALBUM = "Day Ferry"
        const val BLANK = " "
    }
}
