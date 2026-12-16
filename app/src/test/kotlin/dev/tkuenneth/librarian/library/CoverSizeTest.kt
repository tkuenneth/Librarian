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

import androidx.compose.ui.unit.Density
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverSizeTest {

    @Test
    fun inEveryWidth_theCoversFillTheRowAndNoneIsLargerThanItWasSaved() {
        for (density in DENSITIES.map { Density(it) }) {
            val gap = with(density) { COVER_SPACING.roundToPx() }
            for (preferred in listOf(COMPACT_COVER_SIZE, MEDIUM_COVER_SIZE)) {
                for (available in with(density) { preferred.roundToPx() }..WIDEST) {
                    val sizes = density.coverSizesInARow(available, preferred)
                    val case = "$sizes in $available at $density"
                    assertEquals(case, available, sizes.sum() + gap * (sizes.size - 1))
                    assertTrue(case, sizes.all { it in 1..THUMBNAIL_SIDE })
                }
            }
        }
    }

    private companion object {
        val DENSITIES = listOf(1f, 2f, 2.625f, 3.5f)
        const val WIDEST = 4000
    }
}
