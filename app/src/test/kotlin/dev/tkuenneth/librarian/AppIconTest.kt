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

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppIconTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val icon = checkNotNull(context.getDrawable(R.mipmap.ic_launcher) as? AdaptiveIconDrawable) { "The launcher icon is not adaptive" }
    private val monochrome = checkNotNull(icon.monochrome) { "The launcher icon has no themed layer" }

    @Test
    fun theApp_namesTheLauncherIconAsItsIcon() {
        assertEquals(R.mipmap.ic_launcher, context.applicationInfo.icon)
    }

    @Test
    fun theBackground_isOnePlainColour() {
        assertEquals(Color.parseColor(LAVENDER), (icon.background as ColorDrawable).color)
    }

    @Test
    fun theOwlAndItsRecords_areDrawnInTheBrandColours() {
        val colours = icon.foreground.pixels().values.toSet()

        assertTrue("Only $colours", colours.containsAll(BRAND_COLOURS.map(Color::parseColor)))
    }

    @Test
    fun bothLayers_stayInsideTheCircleNoMaskClips_andAreLargeEnough() {
        listOf(icon.foreground, monochrome).forEach { layer ->
            val drawn = layer.pixels().keys

            val outside = drawn.filter { (x, y) -> hypot(x.toDp() - CENTER, y.toDp() - CENTER) > SAFE_RADIUS }
            assertTrue("Drawn outside the safe zone at $outside", outside.isEmpty())
            assertTrue("The drawing is too small", (drawn.maxOf { it.second } - drawn.minOf { it.second }).toDp() >= MINIMUM_SIZE)
        }
    }

    @Test
    fun theThemedIcon_keepsTheFaceOpenAroundEyesAndBeak() {
        val drawn = monochrome.pixels().keys

        assertTrue("An eye is missing", drawn.containsAll(EYES.map { it.toPx() }))
        assertTrue("The beak is missing", BEAK.toPx() in drawn)
        assertTrue("The face is filled", CHEEK.toPx() !in drawn)
    }

    private fun Drawable.pixels(): Map<Pair<Int, Int>, Int> {
        val bitmap = toBitmap(LAYER * SCALE, LAYER * SCALE)
        return (0 until bitmap.height).flatMap { y -> (0 until bitmap.width).map { x -> x to y } }
            .associateWith { (x, y) -> bitmap.getPixel(x, y) }
            .filterValues { Color.alpha(it) > 0 }
    }

    private fun Int.toDp() = toDouble() / SCALE

    private fun Pair<Int, Int>.toPx() = first * SCALE to second * SCALE

    private companion object {
        const val LAVENDER = "#E9DDFF"
        val BRAND_COLOURS = listOf("#290870", "#231167", "#100502")
        const val LAYER = 108
        const val SCALE = 4
        const val CENTER = 54.0
        const val SAFE_RADIUS = 33.0
        const val MINIMUM_SIZE = 48.0
        val EYES = listOf(47 to 37, 61 to 37)
        val BEAK = 54 to 42
        val CHEEK = 47 to 43
    }
}
