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
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.testsupport.EXPANDED_WINDOW
import dev.tkuenneth.librarian.testsupport.GLASS_HARBOUR
import dev.tkuenneth.librarian.testsupport.NIGHT_FERRY
import dev.tkuenneth.librarian.testsupport.PHONE_ON_ITS_SIDE_WINDOW
import dev.tkuenneth.librarian.testsupport.UPRIGHT_PHONE_WINDOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ScanScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val allowCamera = context.getString(R.string.allow_camera)
    private val downloadModel = context.getString(R.string.download_model)
    private val save = context.getString(R.string.save)
    private val dismiss = context.getString(R.string.dismiss)
    private val captureButton = context.getString(R.string.recognize_record)
    private val showInLibrary = context.getString(R.string.show_in_library)
    private val cover = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private val events = mutableListOf<String>()

    private fun show(
        state: ScanState,
        hasCameraPermission: Boolean = true,
        cameraPermanentlyDenied: Boolean = false,
        insets: WindowInsetsCompat = WindowInsetsCompat.Builder().build(),
        tapFocus: TapFocus? = null,
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) { LibrarianTheme {
                ScanScreen(
                    hasCameraPermission = hasCameraPermission,
                    cameraPermanentlyDenied = cameraPermanentlyDenied,
                    surfaceRequest = null,
                    state = state,
                    tapFocus = tapFocus,
                    onRequestCameraPermission = { events += PERMISSION },
                    onOpenSettings = { events += SETTINGS },
                    onViewfinderSize = {},
                    onTapToFocus = { _, _ -> },
                    onDownloadModel = { events += DOWNLOAD },
                    onCapture = { events += CAPTURE },
                    onSave = { events += SAVE },
                    onResume = { events += RESUME },
                    onShowInLibrary = { events += SHOW },
                )
            } }
        }
    }

    private fun assertRecordShown() {
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertIsDisplayed()
        composeTestRule.onNodeWithText(NIGHT_FERRY.artist).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.single)).assertDoesNotExist()
    }

    @Test
    fun aSingle_isShownWithItsBadge() {
        show(ScanState.New(GLASS_HARBOUR, cover))
        composeTestRule.onNodeWithText(context.getString(R.string.single)).assertIsDisplayed()
    }

    @Test
    fun withoutThePermission_theScreenExplainsAndAsksForIt() {
        show(ScanState.New(NIGHT_FERRY, cover), hasCameraPermission = false)
        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_rationale)).assertIsDisplayed()
        composeTestRule.onNodeWithText(NIGHT_FERRY.album).assertDoesNotExist()
        composeTestRule.onNodeWithText(allowCamera).performClick()
        assertEquals(listOf(PERMISSION), events)
    }

    @Test
    fun aPermanentlyDeniedPermission_leadsToTheSettingsInsteadOfAskingAgain() {
        show(ScanState.Ready, hasCameraPermission = false, cameraPermanentlyDenied = true)
        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_denied)).assertIsDisplayed()
        composeTestRule.onNodeWithText(allowCamera).assertDoesNotExist()
        composeTestRule.onNodeWithText(context.getString(R.string.open_settings)).performClick()
        assertEquals(listOf(SETTINGS), events)
    }

    @Test
    fun whenReady_nothingCoversThePreview() {
        show(ScanState.Ready)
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
    fun whenReady_theButtonCaptures() {
        show(ScanState.Ready)
        composeTestRule.onNodeWithContentDescription(captureButton).assertIsDisplayed().performClick()
        assertEquals(listOf(CAPTURE), events)
    }

    @Test
    fun whileTheModelWorks_thatIsShownAndTheButtonDoesNothing() {
        show(ScanState.Recognizing)
        composeTestRule.onNodeWithTag(RECOGNIZING_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(captureButton).performClick()
        assertTrue(events.isEmpty())
    }

    @Test
    fun withoutTheCamera_theButtonDoesNothing() {
        show(ScanState.Ready, hasCameraPermission = false)
        composeTestRule.onNodeWithContentDescription(captureButton).performClick()
        assertTrue(events.isEmpty())
    }

    @Test
    @Config(qualifiers = UPRIGHT_PHONE_WINDOW)
    fun onAnUprightPhone_theButtonIsMediumAndAtTheLowerRight() = assertButton(MEDIUM_FAB)

    @Test
    @Config(qualifiers = PHONE_ON_ITS_SIDE_WINDOW)
    fun inAMediumWideWindow_theButtonIsMediumAndAtTheLowerRight() = assertButton(MEDIUM_FAB)

    @Test
    @Config(qualifiers = EXPANDED_WINDOW)
    fun inAnExpandedWindow_theButtonIsLargeAndAtTheLowerRight() = assertButton(LARGE_FAB)

    @Test
    fun theButton_staysClearOfTheNavigationBarAndTheCameraCutout() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, NAVIGATION_BAR))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, 0, CUTOUT, 0))
            .build()
        show(ScanState.Ready, insets = insets)
        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val button = composeTestRule.onNodeWithContentDescription(captureButton).getUnclippedBoundsInRoot()
        with(composeTestRule.density) {
            button.right.assertIsEqualTo(root.right - CUTOUT.toDp() - FAB_MARGIN, "right")
            button.bottom.assertIsEqualTo(root.bottom - NAVIGATION_BAR.toDp() - FAB_MARGIN, "bottom")
        }
    }

    private fun assertButton(size: Dp) {
        show(ScanState.Ready)
        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val button = composeTestRule.onNodeWithContentDescription(captureButton).getUnclippedBoundsInRoot()
        button.width.assertIsEqualTo(size, "width")
        button.height.assertIsEqualTo(size, "height")
        button.right.assertIsEqualTo(root.right - FAB_MARGIN, "right")
        button.bottom.assertIsEqualTo(root.bottom - FAB_MARGIN, "bottom")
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
        show(ScanState.New(NIGHT_FERRY, cover))
        assertRecordShown()
        composeTestRule.onNodeWithText(showInLibrary).assertDoesNotExist()
        composeTestRule.onNodeWithText(save).performClick()
        assertEquals(listOf(SAVE), events)
    }

    @Test
    fun aNewRecord_canBeDismissed() {
        show(ScanState.New(NIGHT_FERRY, cover))
        composeTestRule.onNodeWithText(dismiss).performClick()
        assertEquals(listOf(RESUME), events)
    }

    @Test
    fun aStoredRecord_canBeShownInTheLibraryButNotSaved() {
        show(ScanState.Stored(NIGHT_FERRY, cover))
        assertRecordShown()
        composeTestRule.onNodeWithText(save).assertDoesNotExist()
        composeTestRule.onNodeWithText(showInLibrary).performClick()
        assertEquals(listOf(SHOW), events)
    }

    @Test
    fun aStoredRecord_canBeDismissed() {
        show(ScanState.Stored(NIGHT_FERRY, cover))
        composeTestRule.onNodeWithText(dismiss).performClick()
        assertEquals(listOf(RESUME), events)
    }

    @Test
    fun aRecord_isShownInADialog() {
        show(ScanState.New(NIGHT_FERRY, cover))
        composeTestRule.onNode(isDialog()).assertIsDisplayed()
    }

    @Test
    fun aTappedSpot_isMarkedWhereItWasTapped() {
        show(ScanState.Ready, tapFocus = TapFocus(TAPPED, isFocused = false))
        val ring = composeTestRule.onNodeWithTag(FOCUS_TAG).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(TAPPED.x, ring.center.x, PIXEL)
        assertEquals(TAPPED.y, ring.center.y, PIXEL)
    }

    @Test
    fun withoutATap_noSpotIsMarked() {
        show(ScanState.Ready)
        composeTestRule.onNodeWithTag(FOCUS_TAG).assertDoesNotExist()
    }

    @Test
    fun whenReady_thereIsNoDialog() {
        show(ScanState.Ready)
        composeTestRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun aPictureWithoutARecord_isReportedAndCanBeDismissed() = assertDismissibleMessage(ScanState.NotRecognized, R.string.not_recognized)

    @Test
    fun aFailedModel_isReportedAndCanBeDismissed() = assertDismissibleMessage(ScanState.Failed, R.string.model_failed)

    private fun assertDismissibleMessage(state: ScanState, message: Int) {
        show(state)
        composeTestRule.onNodeWithText(context.getString(message)).assertIsDisplayed()
        composeTestRule.onNodeWithText(dismiss).performClick()
        assertEquals(listOf(RESUME), events)
    }

    private companion object {
        val TAPPED = Offset(120f, 200f)
        const val PIXEL = 1f
        const val HALF = 0.5f
        const val SHOW = "show"
        const val CAPTURE = "capture"
        val MEDIUM_FAB = 80.dp
        val LARGE_FAB = 96.dp
        val FAB_MARGIN = 16.dp
        const val NAVIGATION_BAR = 48
        const val CUTOUT = 40
        const val PERMISSION = "permission"
        const val SETTINGS = "settings"
        const val DOWNLOAD = "download"
        const val SAVE = "save"
        const val RESUME = "resume"
    }
}
