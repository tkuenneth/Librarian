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

import android.graphics.Rect
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScanAreaTest {

    @Test
    fun theSquare_isCentredInAWideVisibleArea() {
        assertEquals(Rect(300, 20, 1500, 1220), scanRect(Rect(100, 20, 1700, 1220), square = true))
    }

    @Test
    fun theSquare_isCentredInATallVisibleArea() {
        assertEquals(Rect(40, 400, 1240, 1600), scanRect(Rect(40, 0, 1240, 2000), square = true))
    }

    @Test
    fun withoutASquare_theWholeVisibleAreaIsScanned() {
        val visible = Rect(100, 20, 1700, 1220)
        assertEquals(visible, scanRect(visible, square = false))
    }
}
