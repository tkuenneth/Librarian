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

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CoverCropTest {

    private val frame = Bitmap.createBitmap(FRAME_WIDTH, FRAME_HEIGHT, Bitmap.Config.ARGB_8888).apply {
        eraseColor(Color.BLACK)
        setPixel(COVER_LEFT, COVER_TOP, Color.RED)
    }

    @Test
    fun theCover_isCutOutOfTheFrameByItsShares() {
        val cover = frame.cover(CoverBox(top = 0.25f, left = 0.2f, bottom = 0.75f, right = 0.8f))
        assertEquals(6, cover?.width)
        assertEquals(10, cover?.height)
        assertEquals(Color.RED, cover?.getPixel(0, 0))
    }

    @Test
    fun aCoverTooSmallToHoldAPixel_isNoCover() {
        assertNull(frame.cover(CoverBox(top = 0.5f, left = 0.5f, bottom = 0.51f, right = 0.51f)))
    }

    private companion object {
        const val FRAME_WIDTH = 10
        const val FRAME_HEIGHT = 20
        const val COVER_LEFT = 2
        const val COVER_TOP = 5
    }
}
