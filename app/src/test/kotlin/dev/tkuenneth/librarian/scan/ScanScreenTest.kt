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

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScanScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val allowCamera = context.getString(R.string.allow_camera)
    private val downloadModel = context.getString(R.string.download_model)
    private val save = context.getString(R.string.save)
    private val dismiss = context.getString(R.string.dismiss)
    private val showInLibrary = context.getString(R.string.show_in_library)
    private val events = mutableListOf<String>()

    private fun show(
        state: ScanState,
        hasCameraPermission: Boolean = true,
        cameraPermanentlyDenied: Boolean = false,
        squareScanArea: Boolean = true,
    ) {
        composeTestRule.setContent {
            LibrarianTheme {
                ScanScreen(
                    hasCameraPermission = hasCameraPermission,
                    cameraPermanentlyDenied = cameraPermanentlyDenied,
                    squareScanArea = squareScanArea,
                    surfaceRequest = null,
                    state = state,
                    onRequestCameraPermission = { events += PERMISSION },
                    onOpenSettings = { events += SETTINGS },
                    onViewfinderSize = {},
                    onDownloadModel = { events += DOWNLOAD },
                    onSave = { events += SAVE },
                    onResume = { events += RESUME },
                    onShowInLibrary = { events += SHOW },
                )
            }
        }
    }

    private fun assertRecordShown() {
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertIsDisplayed()
        composeTestRule.onNodeWithText(NIGHT_FERRY.artist).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(NIGHT_FERRY.kind.label)).assertDoesNotExist()
    }

    @Test
    fun withoutThePermission_theScreenExplainsAndAsksForIt() {
        show(ScanState.New(NIGHT_FERRY), hasCameraPermission = false)
        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_rationale)).assertIsDisplayed()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertDoesNotExist()
        composeTestRule.onNodeWithText(allowCamera).performClick()
        assertEquals(listOf(PERMISSION), events)
    }

    @Test
    fun aPermanentlyDeniedPermission_leadsToTheSettingsInsteadOfAskingAgain() {
        show(ScanState.Scanning, hasCameraPermission = false, cameraPermanentlyDenied = true)
        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_denied)).assertIsDisplayed()
        composeTestRule.onNodeWithText(allowCamera).assertDoesNotExist()
        composeTestRule.onNodeWithText(context.getString(R.string.open_settings)).performClick()
        assertEquals(listOf(SETTINGS), events)
    }

    @Test
    fun whileScanning_nothingCoversThePreview() {
        show(ScanState.Scanning)
        composeTestRule.onNodeWithText(allowCamera).assertDoesNotExist()
        composeTestRule.onNodeWithText(downloadModel).assertDoesNotExist()
        composeTestRule.onNodeWithText(save).assertDoesNotExist()
    }

    @Test
    fun aMissingModel_isExplainedAndCanBeDownloaded() {
        show(ScanState.ModelMissing)
        composeTestRule.onNodeWithText(context.getString(R.string.model_missing)).assertIsDisplayed()
        composeTestRule.onNodeWithText(downloadModel).performClick()
        assertEquals(listOf(DOWNLOAD), events)
    }

    @Test
    fun aDownloadingModel_isShownWithoutTheDownloadButton() {
        show(ScanState.ModelDownloading(HALF))
        composeTestRule.onNodeWithText(context.getString(R.string.model_downloading)).assertIsDisplayed()
        composeTestRule.onNodeWithText(downloadModel).assertDoesNotExist()
    }

    @Test
    fun aSquareScanArea_dimsTheRestOfThePreview() {
        show(ScanState.Scanning)
        composeTestRule.onNodeWithTag(SCAN_AREA_SCRIM_TAG).assertExists()
    }

    @Test
    fun aScanAreaThatIsTheWholePreview_dimsNothing() {
        show(ScanState.Scanning, squareScanArea = false)
        composeTestRule.onNodeWithTag(SCAN_AREA_SCRIM_TAG).assertDoesNotExist()
    }

    @Test
    fun withoutTheCamera_nothingIsDimmed() {
        show(ScanState.Scanning, hasCameraPermission = false)
        composeTestRule.onNodeWithTag(SCAN_AREA_SCRIM_TAG).assertDoesNotExist()
    }

    @Test
    fun aStartingModel_isShownWithoutTheDownloadButton() {
        show(ScanState.ModelStarting)
        composeTestRule.onNodeWithText(context.getString(R.string.model_starting)).assertIsDisplayed()
        composeTestRule.onNodeWithText(downloadModel).assertDoesNotExist()
    }

    @Test
    fun aModelThatCouldNotStart_isReported() {
        show(ScanState.ModelStartFailed)
        composeTestRule.onNodeWithText(context.getString(R.string.model_start_failed)).assertIsDisplayed()
    }

    @Test
    fun aNewRecord_canBeSaved() {
        show(ScanState.New(NIGHT_FERRY))
        assertRecordShown()
        composeTestRule.onNodeWithText(showInLibrary).assertDoesNotExist()
        composeTestRule.onNodeWithText(save).performClick()
        assertEquals(listOf(SAVE), events)
    }

    @Test
    fun aNewRecord_canBeDismissed() {
        show(ScanState.New(NIGHT_FERRY))
        composeTestRule.onNodeWithText(dismiss).performClick()
        assertEquals(listOf(RESUME), events)
    }

    @Test
    fun aStoredRecord_canBeShownInTheLibraryButNotSaved() {
        show(ScanState.Stored(NIGHT_FERRY))
        assertRecordShown()
        composeTestRule.onNodeWithText(save).assertDoesNotExist()
        composeTestRule.onNodeWithText(showInLibrary).performClick()
        assertEquals(listOf(SHOW), events)
    }

    @Test
    fun aStoredRecord_canBeDismissed() {
        show(ScanState.Stored(NIGHT_FERRY))
        composeTestRule.onNodeWithText(dismiss).performClick()
        assertEquals(listOf(RESUME), events)
    }

    @Test
    fun aRecord_isShownInADialog() {
        show(ScanState.New(NIGHT_FERRY))
        composeTestRule.onNode(isDialog()).assertIsDisplayed()
    }

    @Test
    fun whileScanning_thereIsNoDialog() {
        show(ScanState.Scanning)
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun aFailedModel_isReported() {
        show(ScanState.Failed)
        composeTestRule.onNodeWithText(context.getString(R.string.model_failed)).assertIsDisplayed()
    }

    private companion object {
        const val HALF = 0.5f
        const val SHOW = "show"
        const val PERMISSION = "permission"
        const val SETTINGS = "settings"
        const val DOWNLOAD = "download"
        const val SAVE = "save"
        const val RESUME = "resume"
    }
}
