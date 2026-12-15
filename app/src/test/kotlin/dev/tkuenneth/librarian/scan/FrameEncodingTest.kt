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
import android.graphics.BitmapFactory
import android.graphics.Color
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FrameEncodingTest {

    @Test
    fun aFrame_reachesTheModelWithEveryPixelUnchanged() {
        val pixels = intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.BLACK, Color.WHITE, SLEEVE_GREY)
        val frame = Bitmap.createBitmap(pixels, FRAME_WIDTH, FRAME_HEIGHT, Bitmap.Config.ARGB_8888)
        val encoded = frame.toPng()
        val decoded = BitmapFactory.decodeByteArray(encoded, 0, encoded.size)
        val read = IntArray(pixels.size)
        decoded.getPixels(read, 0, FRAME_WIDTH, 0, 0, FRAME_WIDTH, FRAME_HEIGHT)
        assertEquals(FRAME_WIDTH, decoded.width)
        assertEquals(FRAME_HEIGHT, decoded.height)
        assertArrayEquals(pixels, read)
    }

    private companion object {
        const val FRAME_WIDTH = 3
        const val FRAME_HEIGHT = 2
        val SLEEVE_GREY = Color.rgb(123, 124, 125)
    }
}
