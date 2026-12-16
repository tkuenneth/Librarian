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

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.tkuenneth.librarian.R
import dev.tkuenneth.librarian.record.StoredRecord
import dev.tkuenneth.librarian.scan.THUMBNAIL_SIDE

@Composable
fun CoverDialog(shown: StoredRecord?, onDismiss: () -> Unit) {
    val transition = updateTransition(shown, label = "cover")
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val opacity by transition.animateFloat(transitionSpec = { fade }, label = "cover opacity") { if (it == null) 0f else 1f }
    val stored = transition.targetState ?: transition.currentState ?: return
    val fullSize = with(LocalDensity.current) { THUMBNAIL_SIDE.toDp() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, scrimAlpha = 0f),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Scrim(
                contentDescription = stringResource(R.string.close_cover),
                onClick = onDismiss,
                alpha = { opacity },
            )
            Cover(
                cover = stored.cover,
                modifier = Modifier
                    .safeDrawingPadding()
                    .sizeIn(maxWidth = fullSize, maxHeight = fullSize)
                    .aspectRatio(1f)
                    .graphicsLayer { alpha = opacity }
                    .clip(MaterialTheme.shapes.medium),
                contentDescription = stored.record.album,
            )
        }
    }
}
