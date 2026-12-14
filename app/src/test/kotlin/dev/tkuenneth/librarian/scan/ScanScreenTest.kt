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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.tkuenneth.librarian.LibrarianTheme
import dev.tkuenneth.librarian.R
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
    private var permissionRequests = 0

    private fun show(hasCameraPermission: Boolean, recognized: RecognizedMedia? = null) {
        composeTestRule.setContent {
            LibrarianTheme {
                ScanScreen(
                    hasCameraPermission = hasCameraPermission,
                    surfaceRequest = null,
                    recognized = recognized,
                    onRequestCameraPermission = { permissionRequests++ },
                )
            }
        }
    }

    @Test
    fun withoutThePermission_theScreenExplainsAndAsksForIt() {
        show(hasCameraPermission = false)

        composeTestRule.onNodeWithText(context.getString(R.string.camera_permission_rationale)).assertIsDisplayed()
        composeTestRule.onNodeWithText(allowCamera).performClick()

        assertEquals(1, permissionRequests)
    }

    @Test
    fun withThePermission_theScreenDoesNotAskForIt() {
        show(hasCameraPermission = true)

        composeTestRule.onNodeWithText(allowCamera).assertDoesNotExist()
    }

    @Test
    fun aRecognizedAlbum_isShownWithArtistTitleAndFormat() {
        show(hasCameraPermission = true, recognized = ALBUM)

        composeTestRule.onNodeWithText(ALBUM.title).assertIsDisplayed()
        composeTestRule.onNodeWithText(ALBUM.artist).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.media_format_cd)).assertIsDisplayed()
    }

    @Test
    fun withoutThePermission_aRecognizedAlbumIsNotShown() {
        show(hasCameraPermission = false, recognized = ALBUM)

        composeTestRule.onNodeWithText(ALBUM.title).assertDoesNotExist()
    }

    private companion object {
        val ALBUM = RecognizedMedia(artist = "The Paper Lanterns", title = "Night Ferry", format = MediaFormat.CompactDisc)
    }
}
