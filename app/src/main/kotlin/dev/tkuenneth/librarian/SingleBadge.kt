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

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun BoxScope.SingleBadge() {
    val stripColor = MaterialTheme.colorScheme.tertiary
    Text(
        text = stringResource(R.string.single),
        modifier = Modifier
            .align(AbsoluteAlignment.BottomRight)
            .diagonalInTheBottomRightCorner()
            .drawBehind {
                drawRect(
                    color = stripColor,
                    topLeft = Offset(-size.height, 0f),
                    size = Size(size.width + 2 * size.height, size.height),
                )
            }
            .padding(horizontal = HORIZONTAL_PADDING, vertical = VERTICAL_PADDING),
        color = MaterialTheme.colorScheme.onTertiary,
        maxLines = 1,
        style = MaterialTheme.typography.labelSmall,
    )
}

private fun Modifier.diagonalInTheBottomRightCorner() = layout { measurable, _ ->
    val strip = measurable.measure(Constraints())
    val side = ((strip.width / 2f + strip.height) * DIAGONAL).roundToInt()
    val centre = side - (strip.width + strip.height) / 2f / DIAGONAL
    layout(side, side) {
        strip.placeWithLayer(
            x = (centre - strip.width / 2f).roundToInt(),
            y = (centre - strip.height / 2f).roundToInt(),
        ) {
            rotationZ = STRIP_ROTATION
        }
    }
}

private val DIAGONAL = sqrt(2f)
private const val STRIP_ROTATION = -45f
private val HORIZONTAL_PADDING = 4.dp
private val VERTICAL_PADDING = 2.dp
